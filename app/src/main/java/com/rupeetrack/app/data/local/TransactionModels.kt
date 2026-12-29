package com.rupeetrack.app.data.local

enum class TransactionType {
    DEBIT,
    CREDIT
}

enum class TransactionCategory(val displayName: String) {
    FOOD("Food & Dining"),
    GROCERIES("Groceries"),
    TRANSPORT("Transport"),
    SHOPPING("Shopping"),
    BILLS("Bills & Utilities"),
    HEALTH("Health"),
    ENTERTAINMENT("Entertainment"),
    TRANSFERS("Transfers"),
    SALARY("Salary & Income"),
    OTHER("Other")
}
