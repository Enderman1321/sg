package pl.visualsy.plus.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Reads what is playing in Spotify (or any media player) and sends play/pause/next/prev.
 * Windows: System Media Transport Controls through a hidden PowerShell process (no extra libraries).
 * macOS: AppleScript (Spotify app).  Linux: playerctl (MPRIS).
 * Everything runs on a daemon thread - the render thread only reads the latest snapshot.
 */
public final class MediaBridge {
    private MediaBridge() {}

    /** One snapshot of the player. pos/dur are in seconds, stamp = when pos was measured. */
    public record Track(boolean playing, String title, String artist, String app, double pos, double dur, long stamp) {
        /** Position extrapolated to "now" so the progress bar moves smoothly between polls. */
        public double position() {
            double p = pos + (playing ? (System.currentTimeMillis() - stamp) / 1000.0 : 0.0);
            if (dur > 0) p = Math.min(p, dur);
            return Math.max(0, p);
        }

        public float fraction() {
            return dur <= 0 ? 0f : (float) Math.min(1.0, position() / dur);
        }
    }

    private static final String OS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final boolean WIN = OS.contains("win"), MAC = OS.contains("mac");
    private static final Path CMD_FILE = Path.of(System.getProperty("java.io.tmpdir"), "visualsy_media_cmd.txt");

    private static volatile Track track;
    private static volatile boolean spotifyOnly = true;
    private static volatile String error = "";
    private static volatile boolean running;
    private static Thread thread;
    private static Process proc;

    // ------------------------------------------------------------------ public API

    public static Track track() { return track; }

    public static String error() { return error; }

    public static void setSpotifyOnly(boolean v) { spotifyOnly = v; }

    /** Message to show when nothing is playing. */
    public static String hint() {
        if (!error.isEmpty()) return error;
        return spotifyOnly ? "Open Spotify and press play" : "Start any music player";
    }

    public static synchronized void start() {
        if (thread != null) return;
        running = true;
        thread = new Thread(MediaBridge::run, "visualsy-media");
        thread.setDaemon(true);
        thread.start();
        Runtime.getRuntime().addShutdownHook(new Thread(MediaBridge::stop));
    }

    public static synchronized void stop() {
        running = false;
        if (proc != null) proc.destroyForcibly();
    }

    public static void playPause() { send("playpause"); }

    public static void next() { send("next"); }

    public static void prev() { send("prev"); }

    public static String fmt(double sec) {
        int s = (int) Math.max(0, Math.round(sec));
        return (s / 60) + ":" + String.format(Locale.ROOT, "%02d", s % 60);
    }

    // ------------------------------------------------------------------ commands

    private static void send(String cmd) {
        start();
        Thread t = new Thread(() -> {
            try {
                if (WIN) {
                    Files.writeString(CMD_FILE, cmd, StandardCharsets.UTF_8);
                } else if (MAC) {
                    String a = switch (cmd) {
                        case "next" -> "next track";
                        case "prev" -> "previous track";
                        default -> "playpause";
                    };
                    exec(4000, "osascript", "-e", "tell application \"Spotify\" to " + a);
                } else {
                    String a = switch (cmd) {
                        case "next" -> "next";
                        case "prev" -> "previous";
                        default -> "play-pause";
                    };
                    if (spotifyOnly) exec(4000, "playerctl", "-p", "spotify", a);
                    else exec(4000, "playerctl", a);
                }
            } catch (Exception ignored) {
            }
        }, "visualsy-media-cmd");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------------ polling

    private static void run() {
        try {
            if (WIN) runWindows();
            else runPolling();
        } catch (Throwable t) {
            error = "Music: " + t.getClass().getSimpleName();
        }
    }

    private static void runPolling() throws Exception {
        while (running) {
            try {
                String out = MAC ? pollMac() : pollLinux();
                if (out == null) {
                    if (!MAC) error = "Install 'playerctl' to read Spotify on Linux";
                    track = null;
                } else {
                    error = "";
                    parseDelimited(out);
                }
            } catch (Exception e) {
                track = null;
            }
            Thread.sleep(1000);
        }
    }

    private static String pollLinux() throws Exception {
        String fmt = "{{status}}|||{{title}}|||{{artist}}|||{{position}}|||{{mpris:length}}";
        return spotifyOnly
                ? exec(2500, "playerctl", "-p", "spotify", "metadata", "--format", fmt)
                : exec(2500, "playerctl", "metadata", "--format", fmt);
    }

    private static String pollMac() throws Exception {
        return exec(2500, "osascript",
                "-e", "if application \"Spotify\" is running then",
                "-e", "tell application \"Spotify\" to return (player state as string) & \"|||\" & (name of current track) & \"|||\" & (artist of current track) & \"|||\" & (player position as string) & \"|||\" & (duration of current track as string)",
                "-e", "else",
                "-e", "return \"\"",
                "-e", "end if");
    }

    /** status|||title|||artist|||position|||length   (linux: microseconds, mac: seconds / milliseconds) */
    private static void parseDelimited(String line) {
        if (line == null || line.isBlank()) {
            track = null;
            return;
        }
        String[] p = line.split("\\|\\|\\|", -1);
        if (p.length < 5 || p[1].isBlank()) {
            track = null;
            return;
        }
        boolean playing = p[0].trim().equalsIgnoreCase("playing");
        double pos, dur;
        try {
            double a = Double.parseDouble(p[3].trim().replace(',', '.'));
            double b = Double.parseDouble(p[4].trim().replace(',', '.'));
            if (MAC) { pos = a; dur = b / 1000.0; }
            else { pos = a / 1.0e6; dur = b / 1.0e6; }
        } catch (NumberFormatException e) {
            pos = 0;
            dur = 0;
        }
        track = new Track(playing, p[1].trim(), p[2].trim(), "Spotify", pos, dur, System.currentTimeMillis());
    }

    private static String exec(long timeoutMs, String... cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) sb.append(l);
        }
        if (!p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
            p.destroyForcibly();
            return null;
        }
        return p.exitValue() == 0 ? sb.toString().trim() : null;
    }

    // ------------------------------------------------------------------ windows (SMTC via PowerShell)

    private static final String WIN_SCRIPT = """
            $ErrorActionPreference = 'SilentlyContinue'
            [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
            Add-Type -AssemblyName System.Runtime.WindowsRuntime
            $null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
            $null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
            $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
            function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $null = $t.Wait(-1); $t.Result }
            $mgrType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
            $propType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]
            $mgr = Await ($mgrType::RequestAsync()) $mgrType
            $cf = '%CMDFILE%'
            function Pick {
              foreach ($x in $mgr.GetSessions()) { if ($x.SourceAppUserModelId -match 'spotify') { return $x } }
              return $mgr.GetCurrentSession()
            }
            $tick = 0
            while ($true) {
              $force = $false
              if (Test-Path $cf) {
                try {
                  $cmd = (Get-Content -Raw $cf).Trim()
                  Remove-Item $cf -Force
                  $s = Pick
                  if ($s) {
                    if ($cmd -eq 'playpause') { $null = Await ($s.TryTogglePlayPauseAsync()) ([bool]) }
                    elseif ($cmd -eq 'next') { $null = Await ($s.TrySkipNextAsync()) ([bool]) }
                    elseif ($cmd -eq 'prev') { $null = Await ($s.TrySkipPreviousAsync()) ([bool]) }
                  }
                  Start-Sleep -Milliseconds 300
                  $force = $true
                } catch {}
              }
              if ($force -or ($tick % 4 -eq 0)) {
                try {
                  $out = @()
                  foreach ($s in $mgr.GetSessions()) {
                    $p = Await ($s.TryGetMediaPropertiesAsync()) $propType
                    $i = $s.GetPlaybackInfo()
                    $t = $s.GetTimelineProperties()
                    $pos = $t.Position.TotalSeconds
                    $dur = $t.EndTime.TotalSeconds
                    if ([int]$i.PlaybackStatus -eq 4) {
                      $d = ([DateTimeOffset]::UtcNow - $t.LastUpdatedTime).TotalSeconds
                      if ($d -gt 0 -and ($pos + $d) -le ($dur + 2)) { $pos += $d }
                    }
                    $out += [pscustomobject]@{ app = [string]$s.SourceAppUserModelId; status = [int]$i.PlaybackStatus; title = [string]$p.Title; artist = [string]$p.Artist; pos = [double]$pos; dur = [double]$dur }
                  }
                  if ($out.Count -eq 0) { '[]' } else { ConvertTo-Json -InputObject @($out) -Compress }
                } catch { '[]' }
              }
              $tick++
              Start-Sleep -Milliseconds 250
            }
            """;

    private static void runWindows() throws Exception {
        String script = WIN_SCRIPT.replace("%CMDFILE%", CMD_FILE.toString().replace("'", "''"));
        String b64 = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
        int quickFails = 0;
        while (running) {
            long began = System.currentTimeMillis();
            try {
                ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                        "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-EncodedCommand", b64);
                pb.redirectError(ProcessBuilder.Redirect.DISCARD);
                proc = pb.start();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while (running && (line = r.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("[")) {
                            error = "";
                            parseWindows(line);
                        }
                    }
                }
            } catch (Exception e) {
                error = "PowerShell not available";
            }
            quickFails = System.currentTimeMillis() - began < 4000 ? quickFails + 1 : 0;
            track = null;
            if (quickFails >= 3) {
                error = "Could not read the Windows media session";
                return;
            }
            Thread.sleep(1500);
        }
    }

    private static void parseWindows(String json) {
        try {
            JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
            JsonObject best = null;
            int bestScore = -1;
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                String app = str(o, "app");
                boolean sp = app.toLowerCase(Locale.ROOT).contains("spotify");
                if (spotifyOnly && !sp) continue;
                if (str(o, "title").isBlank()) continue;
                int score = (o.get("status").getAsInt() == 4 ? 2 : 0) + (sp ? 1 : 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = o;
                }
            }
            if (best == null) {
                track = null;
                return;
            }
            String app = str(best, "app").toLowerCase(Locale.ROOT).contains("spotify") ? "Spotify" : cleanApp(str(best, "app"));
            track = new Track(best.get("status").getAsInt() == 4, str(best, "title"), str(best, "artist"), app,
                    num(best, "pos"), num(best, "dur"), System.currentTimeMillis());
        } catch (Exception e) {
            track = null;
        }
    }

    private static String cleanApp(String id) {
        int i = id.lastIndexOf('!');
        if (i >= 0) id = id.substring(i + 1);
        if (id.toLowerCase(Locale.ROOT).endsWith(".exe")) id = id.substring(0, id.length() - 4);
        return id;
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    private static double num(JsonObject o, String k) {
        try {
            double v = o.get(k).getAsDouble();
            return Double.isNaN(v) || Double.isInfinite(v) ? 0 : v;
        } catch (Exception e) {
            return 0;
        }
    }
}
