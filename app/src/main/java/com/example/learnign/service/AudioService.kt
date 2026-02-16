package com.example.learnign.service

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class AudioService : MediaSessionService() {

    private lateinit var player: ExoPlayer
    private var session: MediaSession?= null

    companion object{
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "audio_playback_channel"
    }

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build()
        session = MediaSession.Builder(this, player).build()

//        player.addListener(object : Player.Listener {
//            override fun onIsPlayingChanged(isPlaying: Boolean) {
//
//                if(isPlaying){
//                    createNotificationChannel()
//                    val notification = buildNotification()
//                    startForeground(NOTIFICATION_ID, notification)
//                } else {
//                    stopForeground(false)
//                }
//
//            }
//        })


    }

//    private fun createNotificationChannel() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            val channel = NotificationChannel(
//                CHANNEL_ID,
//                "Audio Playback",
//                NotificationManager.IMPORTANCE_LOW
//            )
//            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
//            manager.createNotificationChannel(channel)
//        }
//    }
//
//    private fun buildNotification(): Notification {
//        val mediaStyle = MediaStyle()
//            .setShowActionsInCompactView(0, 1)
//
//        val playIntent = MediaButtonReceiver.buildMediaButtonPendingIntent(
//            this,
//            PlaybackStateCompat.ACTION_PLAY
//        )
//        val pauseIntent = MediaButtonReceiver.buildMediaButtonPendingIntent(
//            this,
//            PlaybackStateCompat.ACTION_PAUSE
//        )
//
//        val launchIntent: Intent? = packageManager.getLaunchIntentForPackage(packageName)
//        val contentPendingIntent: PendingIntent? = launchIntent?.let {
//            PendingIntent.getActivity(
//                this,
//                0,
//                it,
//                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
//            )
//        }
//
//        return NotificationCompat.Builder(this, CHANNEL_ID)
//            .setContentTitle("Playing Audio")
//            .setContentText("Tap to Open")
//            .setSmallIcon(R.drawable.ic_music_note)
//            .setContentIntent(contentPendingIntent)
//            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
//            .setPriority(NotificationCompat.PRIORITY_LOW)
//            .setOngoing(true)
//            .addAction(ic_media_play, "Play", playIntent)
//            .addAction(ic_media_pause, "Pause", pauseIntent)
//            .setStyle(mediaStyle)
//            .build()
//    }


    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return session
    }

    override fun onDestroy() {
        session?.release()
        player.release()
        session = null
        super.onDestroy()
    }

}