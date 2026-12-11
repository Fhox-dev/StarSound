package com.metrolist.innertube

import org.junit.Test

class InnerTubeApiFactoryTest {
    @Test
    fun createsAndClosesAndroidClientWithoutNetworkAccess() {
        createInnerTubeApi().close()
    }
}
