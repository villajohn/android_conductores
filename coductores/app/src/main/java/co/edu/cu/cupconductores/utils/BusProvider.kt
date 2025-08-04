package co.edu.cu.cupconductores.utils

import com.squareup.otto.Bus
import com.squareup.otto.ThreadEnforcer

class BusProvider {

    companion object {
        val bus = Bus(ThreadEnforcer.ANY)

        fun getBusInstance(): Bus {
            return bus
        }

        private fun BusProvider(){}
    }
}