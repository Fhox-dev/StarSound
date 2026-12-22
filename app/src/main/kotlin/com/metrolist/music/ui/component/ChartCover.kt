package com.metrolist.music.ui.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.metrolist.music.R

/** Lossless renders of the supplied artwork in assets/chart-flags. */
internal fun chartArtworkResource(code: String): Int =
    when (code) {
        "it" -> R.drawable.chart_flag_it
        "ad" -> R.drawable.chart_flag_ad
        "sa" -> R.drawable.chart_flag_sa
        "ar" -> R.drawable.chart_flag_ar
        "au" -> R.drawable.chart_flag_au
        "at" -> R.drawable.chart_flag_at
        "be" -> R.drawable.chart_flag_be
        "by" -> R.drawable.chart_flag_by
        "bo" -> R.drawable.chart_flag_bo
        "br" -> R.drawable.chart_flag_br
        "bg" -> R.drawable.chart_flag_bg
        "ca" -> R.drawable.chart_flag_ca
        "cl" -> R.drawable.chart_flag_cl
        "cy" -> R.drawable.chart_flag_cy
        "co" -> R.drawable.chart_flag_co
        "kr" -> R.drawable.chart_flag_kr
        "cr" -> R.drawable.chart_flag_cr
        "dk" -> R.drawable.chart_flag_dk
        "ec" -> R.drawable.chart_flag_ec
        "eg" -> R.drawable.chart_flag_eg
        "sv" -> R.drawable.chart_flag_sv
        "ae" -> R.drawable.chart_flag_ae
        "ee" -> R.drawable.chart_flag_ee
        "ph" -> R.drawable.chart_flag_ph
        "fi" -> R.drawable.chart_flag_fi
        "fr" -> R.drawable.chart_flag_fr
        "de" -> R.drawable.chart_flag_de
        "jp" -> R.drawable.chart_flag_jp
        "gr" -> R.drawable.chart_flag_gr
        "gt" -> R.drawable.chart_flag_gt
        "hn" -> R.drawable.chart_flag_hn
        "hk" -> R.drawable.chart_flag_hk
        "in" -> R.drawable.chart_flag_in
        "id" -> R.drawable.chart_flag_id
        "ie" -> R.drawable.chart_flag_ie
        "is" -> R.drawable.chart_flag_is
        "il" -> R.drawable.chart_flag_il
        "kz" -> R.drawable.chart_flag_kz
        "lv" -> R.drawable.chart_flag_lv
        "lt" -> R.drawable.chart_flag_lt
        "lu" -> R.drawable.chart_flag_lu
        "my" -> R.drawable.chart_flag_my
        "mt" -> R.drawable.chart_flag_mt
        "ma" -> R.drawable.chart_flag_ma
        "mx" -> R.drawable.chart_flag_mx
        "ni" -> R.drawable.chart_flag_ni
        "ng" -> R.drawable.chart_flag_ng
        "no" -> R.drawable.chart_flag_no
        "nz" -> R.drawable.chart_flag_nz
        "nl" -> R.drawable.chart_flag_nl
        "pk" -> R.drawable.chart_flag_pk
        "pa" -> R.drawable.chart_flag_pa
        "py" -> R.drawable.chart_flag_py
        "pe" -> R.drawable.chart_flag_pe
        "pl" -> R.drawable.chart_flag_pl
        "pt" -> R.drawable.chart_flag_pt
        "gb" -> R.drawable.chart_flag_gb
        "cz" -> R.drawable.chart_flag_cz
        "do" -> R.drawable.chart_flag_do
        "ro" -> R.drawable.chart_flag_ro
        "ru" -> R.drawable.chart_flag_ru
        "sg" -> R.drawable.chart_flag_sg
        "sk" -> R.drawable.chart_flag_sk
        "es" -> R.drawable.chart_flag_es
        "us" -> R.drawable.chart_flag_us
        "sd" -> R.drawable.chart_flag_sd
        "za" -> R.drawable.chart_flag_za
        "se" -> R.drawable.chart_flag_se
        "ch" -> R.drawable.chart_flag_ch
        "tw" -> R.drawable.chart_flag_tw
        "th" -> R.drawable.chart_flag_th
        "tr" -> R.drawable.chart_flag_tr
        "ua" -> R.drawable.chart_flag_ua
        "hu" -> R.drawable.chart_flag_hu
        "uy" -> R.drawable.chart_flag_uy
        "ve" -> R.drawable.chart_flag_ve
        "vn" -> R.drawable.chart_flag_vn
        else -> R.drawable.chart_flag_global
    }

@Composable
internal fun ChartCover(code: String, modifier: Modifier = Modifier) {
    Image(painterResource(chartArtworkResource(code)), null, modifier, contentScale = ContentScale.Crop)
}
