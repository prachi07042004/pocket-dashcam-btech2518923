package com.example.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.pedro.common.ConnectChecker
import com.pedro.library.rtmp.RtmpCamera2

class MainActivity : AppCompatActivity(), ConnectChecker {

    private lateinit var rtmpCamera: RtmpCamera2
    private lateinit var statusText: TextView
    private lateinit var startStopButton: Button

    // TODO: replace ROLLNO with your exact roll number, uppercase, no spaces
    private val rollNo = "BTECH2518923"
    private val rtmpUrl = "rtmp://15.207.177.194:1936/hackathon/${rollNo}_front"

    private val perms = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    private val permCode = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        startStopButton = findViewById(R.id.startStopButton)
        rtmpCamera = RtmpCamera2(applicationContext, this)

        if (!hasPerms()) ActivityCompat.requestPermissions(this, perms, permCode)

        startStopButton.setOnClickListener {
            if (!rtmpCamera.isStreaming) startStreaming() else stopStreaming()
        }
    }

    private fun hasPerms() = perms.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun startStreaming() {
        if (!hasPerms()) {
            statusText.text = "Grant camera & mic permission, then tap Start again"
            ActivityCompat.requestPermissions(this, perms, permCode)
            return
        }
        statusText.text = "Connecting..."
        val videoOk = rtmpCamera.prepareVideo(1280, 720, 25, 1500 * 1024, 2, 0)
        val audioOk = rtmpCamera.prepareAudio()
        if (videoOk && audioOk) {
            rtmpCamera.startStream(rtmpUrl)
            startStopButton.text = "Stop"
        } else {
            statusText.text = "prepareVideo/Audio failed"
        }
    }

    private fun stopStreaming() {
        rtmpCamera.stopStream()
        startStopButton.text = "Start"
        statusText.text = "Stopped"
    }

    override fun onConnectionStarted(url: String) { runOnUiThread { statusText.text = "Connecting: $url" } }
    override fun onConnectionSuccess() { runOnUiThread { statusText.text = "STREAMING" } }
    override fun onConnectionFailed(reason: String) {
        runOnUiThread {
            statusText.text = "Failed: $reason - retrying in 2s"
            if (rtmpCamera.isStreaming) rtmpCamera.stopStream()
            Handler(mainLooper).postDelayed({ startStreaming() }, 2000)
        }
    }
    override fun onNewBitrate(bitrate: Long) {}
    override fun onDisconnect() { runOnUiThread { statusText.text = "Disconnected" } }
    override fun onAuthError() { runOnUiThread { statusText.text = "Auth error" } }
    override fun onAuthSuccess() {}

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permCode) statusText.text = if (hasPerms()) "Ready" else "Permissions denied"
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::rtmpCamera.isInitialized && rtmpCamera.isStreaming) rtmpCamera.stopStream()
    }
}