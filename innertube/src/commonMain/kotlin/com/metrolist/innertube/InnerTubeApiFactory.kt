package com.metrolist.innertube

/** Creates platform-configured InnerTube API client. Caller owns and must close the client. */
expect fun createInnerTubeApi(): InnerTubeApi
