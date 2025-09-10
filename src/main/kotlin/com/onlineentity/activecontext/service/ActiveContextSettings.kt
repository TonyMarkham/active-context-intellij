package com.onlineentity.activecontext.service

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

@Service
@State(
    name = "ActiveContextSettings",
    storages = [Storage("activeContextSettings.xml")]
)
class ActiveContextSettings : PersistentStateComponent<ActiveContextSettings.State> {

    data class State(
        var serverPort: Int = 3000
    )

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, myState)
    }

    var serverPort: Int
        get() = myState.serverPort
        set(value) {
            if (myState.serverPort != value) {
                myState.serverPort = value
                // Notify listeners of port change
                ApplicationManager.getApplication().messageBus
                    .syncPublisher(PortChangeListener.TOPIC)
                    .onPortChanged(value)
            }
        }

    companion object {
        fun getInstance(): ActiveContextSettings = 
            ApplicationManager.getApplication().getService(ActiveContextSettings::class.java)
    }
}

interface PortChangeListener {
    fun onPortChanged(newPort: Int)

    companion object {
        @JvmField
        val TOPIC = com.intellij.util.messages.Topic.create(
            "ActiveContext.PortChange", 
            PortChangeListener::class.java
        )
    }
}
