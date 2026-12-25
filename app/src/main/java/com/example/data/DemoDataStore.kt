package com.example.data

import com.example.model.AppPermission
import com.example.model.AuditLog
import com.example.model.BusinessSettings
import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.CostingMethod
import com.example.model.Employee
import com.example.model.EmployeeRole
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.TxLineItem
import com.example.model.TxStatus
import com.example.model.TxType

/**
 * Completely isolated in-memory demo store for MAISHA TYRE & BATTERY.
 * Demo changes NEVER read from or write to live Firebase Firestore data.
 */
object DemoDataStore {
    const val DEMO_USER_ID = "demo_isolated_maisha"

    fun createSeedSnapshot(nowMillis: Long = System.currentTimeMillis()): BusinessSnapshot {
        val today = DhakaTime.todayKey(nowMillis)
        val yesterday = DhakaTime.todayKey(nowMillis - 86_400_000L)
        val twoDaysAgo = DhakaTime.todayKey(nowMillis - 2 * 86_400_000L)
        val fiveDaysAgo = DhakaTime.todayKey(nowMillis - 5 * 86_400_000L)

        val suppliers = listOf(
            Party(
                id = "sup_1",
                userId = DEMO_USER_ID,
                partyType = PartyType.SUPPLIER.name,
                name = "হামকো ব্যাটারী ডিস্ট্রিবিউটর",
                phone = "01711223344",
                address = "মগবাজার, ঢাকা",
                balanceDue = 35000.0,
                totalVolume = 185000.0,
                notes = "মাসিক ক্রেডিট লিমিট ১,০০,০০০ টাকা"
            ),
            Party(
                id = "sup_2",
                userId = DEMO_USER_ID,
                partyType = PartyType.SUPPLIER.name,
                name = "ইয়োকোহামা ও ডানলপ ইম্পোর্টার",
                phone = "01811556677",
                address = "বাংলা মোটর, ঢাকা",
                balanceDue = 48000.0,
                totalVolume = 240000.0,
                notes = "টায়ারের প্রধান সাপ্লায়ার"
            ),
            Party(
                id = "sup_3",
                userId = DEMO_USER_ID,
                partyType = PartyType.SUPPLIER.name,
                name = "লুকাস ও মবিল ট্রেডার্স",
                phone = "01911889900",
                address = "তেজগাঁও, ঢাকা",
                balanceDue = 0.0,
                totalVolume = 78000.0
            )
        )

        val customers = listOf(
            Party(
                id = "cus_1",
                userId = DEMO_USER_ID,
                partyType = PartyType.CUSTOMER.name,
                name = "মেসার্স করিম ট্রান্সপোর্ট",
                phone = "01722334455",
                address = "গাবতলী, ঢাকা",
                balanceDue = 18500.0,
                totalVolume = 92000.0,
                notes = "নিয়মিত পাইকারি কাস্টমার"
            ),
            Party(
                id = "cus_2",
                userId = DEMO_USER_ID,
                partyType = PartyType.CUSTOMER.name,
                name = "রহিম অটো সার্ভিস",
                phone = "01833445566",
                address = "মিরপুর ১০, ঢাকা",
                balanceDue = 6200.0,
                totalVolume = 41500.0
            ),
            Party(
                id = "cus_3",
                userId = DEMO_USER_ID,
                partyType = PartyType.CUSTOMER.name,
                name = "মোঃ সালাম (ব্যক্তিগত)",
                phone = "01944556677",
                address = "উত্তরা সেক্টর ৭, ঢাকা",
                balanceDue = 0.0,
                totalVolume = 16000.0
            )
        )

        val products = listOf(
            Product(
                id = "prod_1",
                userId = DEMO_USER_ID,
                name = "ডানলপ এনার্জেভ টায়ার",
                sku = "DN-185-65R15",
                barcode = "890100100101",
                category = ProductCategory.TIRE.name,
                brand = "DUNLOP",
                model = "Enasave EC300",
                size = "185/65R15",
                unit = "পিস",
                dealerPrice = 6100.0,
                mrp = 7400.0,
                sellingPrice = 7000.0,
                purchaseCost = 5800.0,
                openingStock = 10,
                currentStock = 12,
                minStock = 4,
                supplierId = "sup_2",
                supplierName = "ইয়োকোহামা ও ডানলপ ইম্পোর্টার"
            ),
            Product(
                id = "prod_2",
                userId = DEMO_USER_ID,
                name = "ইয়োকোহামা ব্লুআর্থ টায়ার",
                sku = "YK-195-65R15",
                barcode = "890100100102",
                category = ProductCategory.TIRE.name,
                brand = "YOKOHAMA",
                model = "BluEarth ES32",
                size = "195/65R15",
                unit = "পিস",
                dealerPrice = 7500.0,
                mrp = 8800.0,
                sellingPrice = 8400.0,
                purchaseCost = 7200.0,
                openingStock = 8,
                currentStock = 6,
                minStock = 3,
                supplierId = "sup_2",
                supplierName = "ইয়োকোহামা ও ডানলপ ইম্পোর্টার"
            ),
            Product(
                id = "prod_3",
                userId = DEMO_USER_ID,
                name = "ব্রিজস্টোন ইকোপিয়া টায়ার",
                sku = "BS-205-55R16",
                barcode = "890100100103",
                category = ProductCategory.TIRE.name,
                brand = "BRIDGESTONE",
                model = "Ecopia EP150",
                size = "205/55R16",
                unit = "পিস",
                dealerPrice = 9200.0,
                mrp = 10800.0,
                sellingPrice = 10400.0,
                purchaseCost = 8800.0,
                openingStock = 6,
                currentStock = 2, // Low stock!
                minStock = 3,
                supplierId = "sup_2",
                supplierName = "ইয়োকোহামা ও ডানলপ ইম্পোর্টার"
            ),
            Product(
                id = "prod_4",
                userId = DEMO_USER_ID,
                name = "হামকো ১২V ৬৫Ah ব্যাটারী",
                sku = "HK-65AH-PRO",
                barcode = "890200200201",
                category = ProductCategory.BATTERY.name,
                brand = "HAMKO",
                model = "HPD 65",
                size = "12V 65Ah",
                unit = "পিস",
                dealerPrice = 7100.0,
                mrp = 8600.0,
                sellingPrice = 8200.0,
                purchaseCost = 6900.0,
                openingStock = 8,
                currentStock = 7,
                minStock = 3,
                supplierId = "sup_1",
                supplierName = "হামকো ব্যাটারী ডিস্ট্রিবিউটর"
            ),
            Product(
                id = "prod_5",
                userId = DEMO_USER_ID,
                name = "লুকাস মেইনটেনেন্স ফ্রি ব্যাটারী",
                sku = "LC-75AH-MF",
                barcode = "890200200202",
                category = ProductCategory.BATTERY.name,
                brand = "LUCAS",
                model = "Ultima MF",
                size = "12V 75Ah",
                unit = "পিস",
                dealerPrice = 8900.0,
                mrp = 10600.0,
                sellingPrice = 10200.0,
                purchaseCost = 8500.0,
                openingStock = 5,
                currentStock = 2, // Low stock!
                minStock = 2,
                supplierId = "sup_3",
                supplierName = "লুকাস ও মবিল ট্রেডার্স"
            ),
            Product(
                id = "prod_6",
                userId = DEMO_USER_ID,
                name = "ভলভো হেভি-ডিউটি ব্যাটারী",
                sku = "VL-100AH-HD",
                barcode = "890200200203",
                category = ProductCategory.BATTERY.name,
                brand = "VOLVO",
                model = "Truck Power",
                size = "12V 100Ah",
                unit = "পিস",
                dealerPrice = 11800.0,
                mrp = 13900.0,
                sellingPrice = 13200.0,
                purchaseCost = 11400.0,
                openingStock = 4,
                currentStock = 3,
                minStock = 2,
                supplierId = "sup_1",
                supplierName = "হামকো ব্যাটারী ডিস্ট্রিবিউটর"
            ),
            Product(
                id = "prod_7",
                userId = DEMO_USER_ID,
                name = "সিনথেটিক ইঞ্জিন অয়েল (৪ লিটার)",
                sku = "MO-5W30-4L",
                barcode = "890300300301",
                category = ProductCategory.ENGINE_OIL.name,
                brand = "LUCAS",
                model = "Synthetic 5W-30",
                size = "4L জার",
                unit = "জার",
                dealerPrice = 2750.0,
                mrp = 3400.0,
                sellingPrice = 3200.0,
                purchaseCost = 2600.0,
                openingStock = 18,
                currentStock = 15,
                minStock = 5,
                supplierId = "sup_3",
                supplierName = "লুকাস ও মবিল ট্রেডার্স"
            ),
            Product(
                id = "prod_8",
                userId = DEMO_USER_ID,
                name = "ব্যাটারী ডিস্টিল্ড ওয়াটার",
                sku = "OT-DW-1L",
                barcode = "890400400401",
                category = ProductCategory.OTHER.name,
                brand = "HAMKO",
                model = "Pure Ion",
                size = "1L বোতল",
                unit = "বোতল",
                dealerPrice = 45.0,
                mrp = 80.0,
                sellingPrice = 70.0,
                purchaseCost = 40.0,
                openingStock = 40,
                currentStock = 34,
                minStock = 10,
                supplierId = "sup_1",
                supplierName = "হামকো ব্যাটারী ডিস্ট্রিবিউটর"
            )
        )

        val transactions = listOf(
            // Earlier purchase (5 days ago) at higher batch cost to showcase FIFO vs Avg
            BusinessTransaction(
                id = "tx_p1",
                userId = DEMO_USER_ID,
                txType = TxType.PURCHASE.name,
                invoiceNo = "MTB-P-1001",
                challanNo = "",
                dateKey = fiveDaysAgo,
                epochMillis = nowMillis - 5 * 86_400_000L,
                partyId = "sup_2",
                partyName = "ইয়োকোহামা ও ডানলপ ইম্পোর্টার",
                items = listOf(
                    TxLineItem("prod_1", "ডানলপ এনার্জেভ টায়ার", "DN-185-65R15", ProductCategory.TIRE.name, "DUNLOP", "পিস", 6, 6100.0, 6100.0, 36600.0)
                ),
                subtotal = 36600.0,
                discount = 0.0,
                totalAmount = 36600.0,
                paidAmount = 20000.0,
                dueAmount = 16600.0,
                cogsAmount = 0.0,
                grossProfit = 0.0,
                paymentMethod = PaymentMethod.BANK.name,
                status = TxStatus.PARTIAL.name,
                notes = "নতুন লট ক্রয়",
                createdBy = DEMO_USER_ID,
                createdByName = "MAISHA-ADMIN"
            ),
            // Yesterday's sale
            BusinessTransaction(
                id = "tx_s1",
                userId = DEMO_USER_ID,
                txType = TxType.SALE.name,
                invoiceNo = "MTB-S-1001",
                challanNo = "MTB-C-1001",
                dateKey = yesterday,
                epochMillis = nowMillis - 86_400_000L,
                partyId = "cus_1",
                partyName = "মেসার্স করিম ট্রান্সপোর্ট",
                items = listOf(
                    TxLineItem("prod_1", "ডানলপ এনার্জেভ টায়ার", "DN-185-65R15", ProductCategory.TIRE.name, "DUNLOP", "পিস", 4, 7000.0, 5800.0, 28000.0),
                    TxLineItem("prod_4", "হামকো ১২V ৬৫Ah ব্যাটারী", "HK-65AH-PRO", ProductCategory.BATTERY.name, "HAMKO", "পিস", 1, 8200.0, 6900.0, 8200.0)
                ),
                subtotal = 36200.0,
                discount = 700.0,
                totalAmount = 35500.0,
                paidAmount = 17000.0,
                dueAmount = 18500.0,
                cogsAmount = 30100.0,
                grossProfit = 5400.0,
                paymentMethod = PaymentMethod.MIXED.name,
                status = TxStatus.PARTIAL.name,
                notes = "আংশিক বাকি বিক্রয়",
                createdBy = DEMO_USER_ID,
                createdByName = "MAISHA-ADMIN"
            ),
            // Today's sale 1
            BusinessTransaction(
                id = "tx_s2",
                userId = DEMO_USER_ID,
                txType = TxType.SALE.name,
                invoiceNo = "MTB-S-1002",
                challanNo = "MTB-C-1002",
                dateKey = today,
                epochMillis = nowMillis - 7_200_000L,
                partyId = "cus_3",
                partyName = "মোঃ সালাম (ব্যক্তিগত)",
                items = listOf(
                    TxLineItem("prod_2", "ইয়োকোহামা ব্লুআর্থ টায়ার", "YK-195-65R15", ProductCategory.TIRE.name, "YOKOHAMA", "পিস", 2, 8400.0, 7200.0, 16800.0),
                    TxLineItem("prod_7", "সিনথেটিক ইঞ্জিন অয়েল (৪ লিটার)", "MO-5W30-4L", ProductCategory.ENGINE_OIL.name, "LUCAS", "জার", 1, 3200.0, 2600.0, 3200.0)
                ),
                subtotal = 20000.0,
                discount = 500.0,
                totalAmount = 19500.0,
                paidAmount = 19500.0,
                dueAmount = 0.0,
                cogsAmount = 17000.0,
                grossProfit = 2500.0,
                paymentMethod = PaymentMethod.CASH.name,
                status = TxStatus.PAID.name,
                createdBy = DEMO_USER_ID,
                createdByName = "MAISHA-ADMIN"
            ),
            // Today's sale 2 (credit/partial)
            BusinessTransaction(
                id = "tx_s3",
                userId = DEMO_USER_ID,
                txType = TxType.SALE.name,
                invoiceNo = "MTB-S-1003",
                challanNo = "MTB-C-1003",
                dateKey = today,
                epochMillis = nowMillis - 3_600_000L,
                partyId = "cus_2",
                partyName = "রহিম অটো সার্ভিস",
                items = listOf(
                    TxLineItem("prod_5", "লুকাস মেইনটেনেন্স ফ্রি ব্যাটারী", "LC-75AH-MF", ProductCategory.BATTERY.name, "LUCAS", "পিস", 1, 10200.0, 8500.0, 10200.0),
                    TxLineItem("prod_7", "সিনথেটিক ইঞ্জিন অয়েল (৪ লিটার)", "MO-5W30-4L", ProductCategory.ENGINE_OIL.name, "LUCAS", "জার", 2, 3200.0, 2600.0, 6400.0)
                ),
                subtotal = 16600.0,
                discount = 400.0,
                totalAmount = 16200.0,
                paidAmount = 10000.0,
                dueAmount = 6200.0,
                cogsAmount = 13700.0,
                grossProfit = 2500.0,
                paymentMethod = PaymentMethod.BKASH.name,
                status = TxStatus.PARTIAL.name,
                createdBy = DEMO_USER_ID,
                createdByName = "MAISHA-ADMIN"
            ),
            // Today's purchase (shows profit is NOT sales - today's purchases!)
            BusinessTransaction(
                id = "tx_p2",
                userId = DEMO_USER_ID,
                txType = TxType.PURCHASE.name,
                invoiceNo = "MTB-P-1002",
                dateKey = today,
                epochMillis = nowMillis - 10_800_000L,
                partyId = "sup_1",
                partyName = "হামকো ব্যাটারী ডিস্ট্রিবিউটর",
                items = listOf(
                    TxLineItem("prod_4", "হামকো ১২V ৬৫Ah ব্যাটারী", "HK-65AH-PRO", ProductCategory.BATTERY.name, "HAMKO", "পিস", 4, 7000.0, 7000.0, 28000.0)
                ),
                subtotal = 28000.0,
                discount = 0.0,
                totalAmount = 28000.0,
                paidAmount = 10000.0,
                dueAmount = 18000.0,
                cogsAmount = 0.0,
                grossProfit = 0.0,
                paymentMethod = PaymentMethod.CASH.name,
                status = TxStatus.PARTIAL.name,
                notes = "আজকের ব্যাটারী স্টক ইন",
                createdBy = DEMO_USER_ID,
                createdByName = "MAISHA-ADMIN"
            )
        )

        val expenses = listOf(
            Expense(
                id = "exp_1",
                userId = DEMO_USER_ID,
                title = "ডেলিভারি ভ্যান ভাড়া",
                category = ExpenseCategory.TRANSPORT.name,
                amount = 650.0,
                paymentMethod = PaymentMethod.CASH.name,
                dateKey = today,
                epochMillis = nowMillis - 5_400_000L,
                createdBy = DEMO_USER_ID
            ),
            Expense(
                id = "exp_2",
                userId = DEMO_USER_ID,
                title = "দোকানের চা-নাস্তা ও আপ্যায়ন",
                category = ExpenseCategory.TEA_SNACKS.name,
                amount = 280.0,
                paymentMethod = PaymentMethod.CASH.name,
                dateKey = today,
                epochMillis = nowMillis - 2_000_000L,
                createdBy = DEMO_USER_ID
            ),
            Expense(
                id = "exp_3",
                userId = DEMO_USER_ID,
                title = "দোকান ভাড়া (অগ্রিম কিস্তি)",
                category = ExpenseCategory.RENT.name,
                amount = 15000.0,
                paymentMethod = PaymentMethod.BANK.name,
                dateKey = twoDaysAgo,
                epochMillis = nowMillis - 2 * 86_400_000L,
                createdBy = DEMO_USER_ID
            )
        )

        val payments = listOf(
            PaymentRecord(
                id = "pay_1",
                userId = DEMO_USER_ID,
                partyId = "cus_1",
                partyName = "মেসার্স করিম ট্রান্সপোর্ট",
                partyType = PartyType.CUSTOMER.name,
                direction = "IN",
                amount = 5000.0,
                paymentMethod = PaymentMethod.BKASH.name,
                referenceNo = "TRX-90812",
                dateKey = today,
                epochMillis = nowMillis - 4_000_000L,
                notes = "বাকি আদায়",
                createdBy = DEMO_USER_ID
            ),
            PaymentRecord(
                id = "pay_2",
                userId = DEMO_USER_ID,
                partyId = "sup_2",
                partyName = "ইয়োকোহামা ও ডানলপ ইম্পোর্টার",
                partyType = PartyType.SUPPLIER.name,
                direction = "OUT",
                amount = 10000.0,
                paymentMethod = PaymentMethod.BANK.name,
                referenceNo = "CHQ-4410",
                dateKey = yesterday,
                epochMillis = nowMillis - 86_400_000L,
                notes = "সাপ্লায়ার পেমেন্ট",
                createdBy = DEMO_USER_ID
            )
        )

        val employees = listOf(
            Employee(
                id = "emp_admin",
                userId = DEMO_USER_ID,
                employeeCode = "MAISHA-ADMIN",
                name = "প্রধান অ্যাডমিন",
                email = "admin@maishatyre.bd",
                phone = "01912733084",
                role = EmployeeRole.ADMIN.name,
                permissions = AppPermission.entries.map { it.name },
                active = true
            ),
            Employee(
                id = "emp_2",
                userId = DEMO_USER_ID,
                employeeCode = "MTB-EMP-02",
                name = "তানভীর আহমেদ",
                email = "tanvir@maishatyre.bd",
                phone = "01712000111",
                role = EmployeeRole.CASHIER.name,
                permissions = EmployeeRole.CASHIER.defaultPermissions,
                active = true
            ),
            Employee(
                id = "emp_3",
                userId = DEMO_USER_ID,
                employeeCode = "MTB-EMP-03",
                name = "কামরুল হাসান",
                email = "kamrul@maishatyre.bd",
                phone = "01819000222",
                role = EmployeeRole.INVENTORY_CLERK.name,
                permissions = EmployeeRole.INVENTORY_CLERK.defaultPermissions,
                active = true
            )
        )

        val logs = listOf(
            AuditLog(
                id = "log_1",
                userId = DEMO_USER_ID,
                action = "DEMO_INIT",
                module = "SYSTEM",
                summary = "আইসোলেটেড ডেমো মোড চালু হয়েছে — লাইভ ডেটা সম্পূর্ণ সুরক্ষিত",
                actorName = "MAISHA-ADMIN",
                dateKey = today,
                epochMillis = nowMillis - 12_000_000L
            ),
            AuditLog(
                id = "log_2",
                userId = DEMO_USER_ID,
                action = "CREATE_SALE",
                module = "SALES",
                summary = "বিক্রয় ইনভয়েস MTB-S-1003 তৈরি হয়েছে (৳ 16,200)",
                actorName = "MAISHA-ADMIN",
                dateKey = today,
                epochMillis = nowMillis - 3_600_000L
            )
        )

        val settings = BusinessSettings(
            id = "business",
            userId = DEMO_USER_ID,
            businessName = "মাইশা টায়ার এন্ড ব্যাটারী",
            businessNameEn = "MAISHA TYRE & BATTERY",
            phone = "01912733084",
            address = "ঢাকা, বাংলাদেশ",
            currency = "BDT",
            timezone = "Asia/Dhaka",
            adminLoginId = "MAISHA-ADMIN",
            costingMethod = CostingMethod.FIFO.name,
            invoicePrefix = "MTB-S",
            purchasePrefix = "MTB-P",
            challanPrefix = "MTB-C",
            nextSaleSeq = 1004L,
            nextPurchaseSeq = 1003L,
            nextChallanSeq = 1004L
        )

        return BusinessSnapshot(
            products = products,
            parties = customers + suppliers,
            transactions = transactions,
            payments = payments,
            expenses = expenses,
            employees = employees,
            auditLogs = logs,
            settings = settings
        )
    }
}
