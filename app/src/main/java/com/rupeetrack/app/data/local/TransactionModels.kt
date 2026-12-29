package com.rupeetrack.app.data.local

enum class TransactionType {
    DEBIT,
    CREDIT
}

enum class TransactionCategory(val displayName: String) {
    BILLS("Bills"),
    EMI("EMI"),
    ENTERTAINMENT("Entertainment"),
    FOOD("Food & Drinks"),
    FUEL("Fuel"),
    GROCERIES("Groceries"),
    HEALTH("Health"),
    INVESTMENT("Investment"),
    OTHER("Other"),
    SHOPPING("Shopping"),
    TRANSFERS("Transfer"),
    TRANSPORT("Travel"),
    SALARY("Salary")
}
