package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.AppLanguage
import com.example.data.CategoryItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.ProductItem
import com.example.data.UserProfile
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AnalyticsSnapshot(
    val totalRevenueUzs: Long,
    val activeOrdersCount: Int,
    val deliveredOrdersCount: Int,
    val cancelledOrdersCount: Int,
    val totalCustomersCount: Int,
    val lowStockProductsCount: Int,
    val averageOrderValueUzs: Long,
    val ordersByStatus: Map<OrderStatus, Int>,
    val revenueByCategory: List<Pair<String, Long>>
)

object ReportExporter {

    fun computeAnalytics(
        orders: List<OrderRecord>,
        products: List<ProductItem>,
        categories: List<CategoryItem>,
        customers: List<UserProfile>,
        language: AppLanguage
    ): AnalyticsSnapshot {
        val validOrders = orders.filter { it.statusEnum != OrderStatus.CANCELLED }
        val totalRevenue = validOrders.sumOf { it.totalUzs }
        val delivered = orders.count { it.statusEnum == OrderStatus.DELIVERED }
        val cancelled = orders.count { it.statusEnum == OrderStatus.CANCELLED }
        val active = orders.count {
            it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED
        }
        val avgOrder = if (validOrders.isNotEmpty()) totalRevenue / validOrders.size else 0L
        val lowStock = products.count { it.active && it.stock <= 10L }

        val byStatus = OrderStatus.entries.associateWith { status ->
            orders.count { it.statusEnum == status }
        }

        val productCategoryMap = products.associate { it.id to it.categoryId }
        val categoryNameMap = categories.associate { it.id to it.localizedName(language) }
        val categoryTotals = mutableMapOf<String, Long>()
        validOrders.forEach { order ->
            order.items.forEach { line ->
                val catId = productCategoryMap[line.productId] ?: "other"
                val catName = categoryNameMap[catId] ?: "GREENLEAF"
                categoryTotals[catName] = (categoryTotals[catName] ?: 0L) + (line.priceUzs * line.quantity)
            }
        }
        val sortedCats = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        return AnalyticsSnapshot(
            totalRevenueUzs = totalRevenue,
            activeOrdersCount = active,
            deliveredOrdersCount = delivered,
            cancelledOrdersCount = cancelled,
            totalCustomersCount = customers.size,
            lowStockProductsCount = lowStock,
            averageOrderValueUzs = avgOrder,
            ordersByStatus = byStatus,
            revenueByCategory = sortedCats
        )
    }

    fun writePdfReport(
        outputStream: OutputStream,
        analytics: AnalyticsSnapshot,
        orders: List<OrderRecord>,
        products: List<ProductItem>,
        language: AppLanguage
    ) {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.parseColor("#174D38") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#E5E9E5")
            textSize = 11f
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#174D38")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#202820")
            textSize = 10.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#777D76")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D8DDD6")
            strokeWidth = 1f
        }

        // Top Brand Banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerBgPaint)
        canvas.drawText("GREENLEAF UZBEKISTAN", 32f, 38f, titlePaint)
        val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        val subtitle = if (language == AppLanguage.UZ) {
            "Analitika va buyurtmalar hisoboti • $dateStr"
        } else {
            "Отчёт по аналитике и заказам • $dateStr"
        }
        canvas.drawText(subtitle, 32f, 60f, subHeaderPaint)

        var y = 114f
        canvas.drawText(
            if (language == AppLanguage.UZ) "Asosiy ko'rsatkichlar" else "Ключевые показатели",
            32f, y, sectionPaint
        )
        y += 22f
        val kpis = listOf(
            (if (language == AppLanguage.UZ) "Umumiy tushum: " else "Общая выручка: ") + formatUzs(analytics.totalRevenueUzs, language),
            (if (language == AppLanguage.UZ) "O'rtacha chek: " else "Средний чек: ") + formatUzs(analytics.averageOrderValueUzs, language),
            (if (language == AppLanguage.UZ) "Faol buyurtmalar: " else "Активные заказы: ") + analytics.activeOrdersCount,
            (if (language == AppLanguage.UZ) "Yetkazilgan: " else "Доставлено: ") + analytics.deliveredOrdersCount,
            (if (language == AppLanguage.UZ) "Mijozlar bazasi: " else "Клиентов в базе: ") + analytics.totalCustomersCount,
            (if (language == AppLanguage.UZ) "Kam qoldi (<=10): " else "Мало на складе (<=10): ") + analytics.lowStockProductsCount
        )
        kpis.forEach { kpi ->
            canvas.drawText("• $kpi", 36f, y, bodyPaint)
            y += 18f
        }

        y += 10f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 24f

        canvas.drawText(
            if (language == AppLanguage.UZ) "Oxirgi buyurtmalar (${orders.size})" else "Последние заказы (${orders.size})",
            32f, y, sectionPaint
        )
        y += 20f

        orders.take(40).forEach { order ->
            if (y > pageHeight - 60) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            val rowText = "${order.orderNumber}  |  ${order.customerName.take(20)}  |  ${order.city}  |  ${order.status.uppercase()}  |  ${formatUzs(order.totalUzs, language)}"
            canvas.drawText(rowText, 32f, y, bodyPaint)
            y += 14f
            canvas.drawText("${order.customerPhone} • ${order.items.size} поз.", 42f, y, mutedPaint)
            y += 16f
        }

        y += 12f
        if (y > pageHeight - 90) {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 48f
        }
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 24f
        canvas.drawText(
            if (language == AppLanguage.UZ) "Ombor qoldig'i (${products.size})" else "Остатки склада (${products.size})",
            32f, y, sectionPaint
        )
        y += 20f
        products.take(30).forEach { prod ->
            if (y > pageHeight - 40) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            canvas.drawText(
                "${prod.brand} • ${prod.localizedName(language).take(32)} — ${prod.stock} шт. (${formatUzs(prod.priceUzs, language)})",
                32f, y, bodyPaint
            )
            y += 16f
        }

        document.finishPage(page)
        outputStream.use { document.writeTo(it) }
        document.close()
    }

    fun writeExcelCsvReport(
        outputStream: OutputStream,
        analytics: AnalyticsSnapshot,
        orders: List<OrderRecord>,
        products: List<ProductItem>,
        customers: List<UserProfile>
    ) {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Cyrillic/Latin cleanly
        sb.append('\uFEFF')
        sb.appendLine("GREENLEAF UZBEKISTAN — ANALYTICS & INVENTORY EXPORT")
        sb.appendLine("Generated,${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())}")
        sb.appendLine("Total Revenue (UZS),${analytics.totalRevenueUzs}")
        sb.appendLine("Average Order Value (UZS),${analytics.averageOrderValueUzs}")
        sb.appendLine("Active Orders,${analytics.activeOrdersCount}")
        sb.appendLine("Delivered Orders,${analytics.deliveredOrdersCount}")
        sb.appendLine("Customers Count,${analytics.totalCustomersCount}")
        sb.appendLine()
        sb.appendLine("ORDERS")
        sb.appendLine("Order Number,Customer,Phone,City,Delivery,Payment,Status,Subtotal UZS,Delivery UZS,Total UZS")
        orders.forEach { o ->
            sb.appendLine(
                listOf(
                    csvCell(o.orderNumber),
                    csvCell(o.customerName),
                    csvCell(o.customerPhone),
                    csvCell(o.city),
                    csvCell(o.deliveryMethod),
                    csvCell(o.paymentMethod),
                    csvCell(o.status),
                    o.subtotalUzs.toString(),
                    o.deliveryFeeUzs.toString(),
                    o.totalUzs.toString()
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("INVENTORY")
        sb.appendLine("Brand,Name RU,Name UZ,Category ID,Price UZS,Original Price UZS,Stock,Active")
        products.forEach { p ->
            sb.appendLine(
                listOf(
                    csvCell(p.brand),
                    csvCell(p.nameRu),
                    csvCell(p.nameUz),
                    csvCell(p.categoryId),
                    p.priceUzs.toString(),
                    p.originalPriceUzs.toString(),
                    p.stock.toString(),
                    p.active.toString()
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("CUSTOMERS")
        sb.appendLine("Name,Email,Phone,City,Role,Orders Count,Total Spent UZS")
        customers.forEach { c ->
            sb.appendLine(
                listOf(
                    csvCell(c.fullName),
                    csvCell(c.email),
                    csvCell(c.phone),
                    csvCell(c.city),
                    csvCell(c.role),
                    c.ordersCount.toString(),
                    c.totalSpentUzs.toString()
                ).joinToString(",")
            )
        }
        outputStream.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
    }

    private fun csvCell(raw: String): String {
        val safe = raw.replace("\"", "\"\"").replace("\n", " ")
        return "\"$safe\""
    }
}
