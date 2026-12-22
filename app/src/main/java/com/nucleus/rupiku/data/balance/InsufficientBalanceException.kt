package com.nucleus.rupiku.data.balance

import com.nucleus.rupiku.domain.FundSource

class InsufficientBalanceException(val source: FundSource, val shortfall: Long) : Exception()
