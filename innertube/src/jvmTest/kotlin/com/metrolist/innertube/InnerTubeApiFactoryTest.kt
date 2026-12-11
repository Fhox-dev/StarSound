package com.metrolist.innertube

import kotlin.test.Test

class InnerTubeApiFactoryTest {
    @Test
    fun createsAndClosesDesktopClientWithoutNetworkAccess() {
        createInnerTubeApi().close()
    }
}
