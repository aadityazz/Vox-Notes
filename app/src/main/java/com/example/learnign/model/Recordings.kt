package com.example.learnign.model

data class Recordings(
    var uid: String = "",
    var rid: String = "",
    var title: String = "",
    var recording: String = "",
    var duration: String = "",
    var date: String = ""
) {
    override fun toString(): String {
        return "Recordings(uid='$uid', rid='$rid', title='$title', date='$date', duration='$duration', recording='$recording')"
    }
}