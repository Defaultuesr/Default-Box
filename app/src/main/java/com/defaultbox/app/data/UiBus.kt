package com.defaultbox.app.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object SnackbarBus {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()
    fun show(message: String) {
        _messages.tryEmit(message)
    }
}

object ChatScreenEventBus {
    private val _newChat = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val newChat = _newChat.asSharedFlow()
    fun newChat() {
        _newChat.tryEmit(Unit)
    }
}

object FileAttachBus {
    private val _files = MutableSharedFlow<AttachedFile>(extraBufferCapacity = 4)
    val files = _files.asSharedFlow()
    fun emit(file: AttachedFile) {
        _files.tryEmit(file)
    }
}
