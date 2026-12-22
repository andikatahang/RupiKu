package com.nucleus.rupiku.domain

/** Sumber dana: [pocketId] null berarti bagian Tak dialokasikan dari aset itu. */
data class FundSource(val assetId: Long, val pocketId: Long?)
