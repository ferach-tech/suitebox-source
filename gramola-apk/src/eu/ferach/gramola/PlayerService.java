package eu.ferach.gramola;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.*;
import java.util.*;

/** El so continua amb la pantalla apagada, amb controls a la notificació i als auriculars. */
public class PlayerService extends Service {
    static PlayerService running;
    static Item now;
    static String error = "";
    private static final List<Item> queue = new ArrayList<>();

    private MediaPlayer player;
    private boolean ready, wantPlay;
    private MediaSession session;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable keep = new Runnable() { public void run() { remember(); handler.postDelayed(this, 5000); } };
    private final BroadcastReceiver noisy = new BroadcastReceiver() {       // s'han tret els auriculars
        public void onReceive(Context c, Intent i) { pause(); }
    };

    static void play(Context c, Item item, List<Item> next) {
        if (now != null && now.url.equals(item.url) && running != null) { running.toggle(); return; }
        if (running != null) running.remember();
        queue.clear();
        queue.addAll(next);
        now = item;
        c.startForegroundService(new Intent(c, PlayerService.class).setAction("load"));
    }

    @Override public void onCreate() {
        super.onCreate();
        running = this;
        audio = getSystemService(AudioManager.class);
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("so", getString(R.string.g_playback), NotificationManager.IMPORTANCE_LOW));
        session = new MediaSession(this, "gramola");
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { resume(); }
            @Override public void onPause() { pause(); }
            @Override public void onSkipToNext() { jump(30000); }
            @Override public void onSkipToPrevious() { jump(-30000); }
            @Override public void onFastForward() { jump(30000); }
            @Override public void onRewind() { jump(-30000); }
            @Override public void onSeekTo(long ms) { seek((int) ms); }
            @Override public void onStop() { quit(); }
        });
        session.setActive(true);
        registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        handler.postDelayed(keep, 5000);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String a = i == null ? null : i.getAction();
        if (now == null) { startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); quit(); return START_NOT_STICKY; }
        startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        if ("load".equals(a)) load();
        else if ("toggle".equals(a)) toggle();
        else if ("back".equals(a)) jump(-30000);
        else if ("forward".equals(a)) jump(30000);
        else if ("quit".equals(a)) quit();
        return START_NOT_STICKY;
    }

    private void load() {
        release();
        error = "";
        wantPlay = true;
        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        player.setOnPreparedListener(p -> {
            ready = true;
            int at = Store.position(this, now.url);
            if (at > 0 && at < p.getDuration() - 15000) p.seekTo(at);
            if (wantPlay) resume();
        });
        player.setOnCompletionListener(p -> {
            Store.position(this, now.url, 0);
            if (queue.isEmpty()) { wantPlay = false; refresh(); }
            else { now = queue.remove(0); load(); }
        });
        player.setOnErrorListener((p, what, extra) -> { error = getString(R.string.g_cannot_play); ready = false; wantPlay = false; refresh(); return true; });
        try {
            player.setDataSource(this, Uri.parse(Net.secure(now.url)));
            player.prepareAsync();
        } catch (Exception e) { error = getString(R.string.g_cannot_play); }
        refresh();
    }

    boolean playing() { return ready && player.isPlaying(); }
    int position() { return ready ? player.getCurrentPosition() : 0; }
    int duration() { return ready ? Math.max(0, player.getDuration()) : 0; }
    int audioSession() { return player == null ? 0 : player.getAudioSessionId(); }

    void toggle() { if (playing()) pause(); else resume(); }

    void resume() {
        if (!ready) { if (error.isEmpty()) wantPlay = true; else load(); return; }
        if (focus == null) {
            focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setOnAudioFocusChangeListener(f -> { if (f < 0) pause(); }).build();
        }
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        player.start();
        refresh();
    }

    void pause() {
        wantPlay = false;
        if (playing()) { player.pause(); remember(); }
        refresh();
    }

    void seek(int ms) {
        if (!ready) return;
        player.seekTo(Math.max(0, Math.min(duration(), ms)));
        refresh();
    }

    void jump(int ms) { seek(position() + ms); }

    void remember() {
        if (ready && now != null && duration() > 0)
            Store.position(this, now.url, position() > duration() - 15000 ? 0 : position());
    }

    void quit() {
        remember();
        release();
        now = null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void release() {
        ready = false;
        if (player != null) player.release();
        player = null;
    }

    private void refresh() {
        if (now == null) return;
        session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, now.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, now.date).putLong(MediaMetadata.METADATA_KEY_DURATION, duration()).build());
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SEEK_TO
                        | PlaybackState.ACTION_REWIND | PlaybackState.ACTION_FAST_FORWARD | PlaybackState.ACTION_STOP)
                .setState(playing() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, position(), playing() ? 1 : 0).build());
        // el sistema triga un moment a donar isPlaying després de start/pause
        getSystemService(NotificationManager.class).notify(1, notification());
    }

    private Notification.Action action(int icon, String label, String what) {
        PendingIntent p = PendingIntent.getService(this, what.hashCode(), new Intent(this, PlayerService.class).setAction(what), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, icon), label, p).build();
    }

    private Notification notification() {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "so").setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(now == null ? "Gramola" : now.title).setContentText(now == null ? "" : now.date)
                .setContentIntent(open).setOngoing(playing()).setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(action(android.R.drawable.ic_media_rew, "-30 s", "back"))
                .addAction(action(playing() ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play, "Play/pausa", "toggle"))
                .addAction(action(android.R.drawable.ic_media_ff, "+30 s", "forward"))
                .addAction(action(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.g_stop), "quit"))
                .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0, 1, 2))
                .build();
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(keep);
        unregisterReceiver(noisy);
        if (focus != null) audio.abandonAudioFocusRequest(focus);
        release();
        session.release();
        running = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
