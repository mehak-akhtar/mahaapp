package com.maha.zeedonutz.util

import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.maha.zeedonutz.Model.OrderModel
import com.maha.zeedonutz.R
import com.maha.zeedonutz.databinding.ActivityRevenueAnalyticsBinding
import com.maha.zeedonutz.repository.OrderRepository
import java.text.SimpleDateFormat
import java.util.*

class RevenueAnalyticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRevenueAnalyticsBinding
    private val orderRepo = OrderRepository()
    private var allOrders: List<OrderModel> = emptyList()
    private var currentFilteredOrders: List<OrderModel> = emptyList()
    private var currentStartTime = 0L
    private var currentEndTime = 0L

    private var customStartDate: Calendar = Calendar.getInstance()
    private var customEndDate: Calendar = Calendar.getInstance()
    private val sdfDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val sdfFull = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRevenueAnalyticsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupDatePickers()
        setupPdfButton()

        orderRepo.getAllOrders { isSuccess, orders, errorMsg ->
            if (isSuccess && orders != null) {
                allOrders = orders
                onFilterSelected(R.id.chipWeek)
            } else {
                Toast.makeText(this, "Failed to load data: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }

        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            onFilterSelected(checkedIds[0])
        }
    }

    private fun onFilterSelected(chipId: Int) {
        val startCal = Calendar.getInstance()
        val endCal = Calendar.getInstance()

        binding.layoutCustomRange.visibility = View.GONE

        when (chipId) {
            R.id.chipToday -> {
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                endCal.time = Date()
                processDataForRange(startCal.timeInMillis, endCal.timeInMillis)
            }
            R.id.chipWeek -> {
                startCal.add(Calendar.DAY_OF_YEAR, -7)
                processDataForRange(startCal.timeInMillis, endCal.timeInMillis)
            }
            R.id.chipMonth -> {
                startCal.add(Calendar.MONTH, -1)
                processDataForRange(startCal.timeInMillis, endCal.timeInMillis)
            }
            R.id.chipCustom -> {
                binding.layoutCustomRange.visibility = View.VISIBLE
                applyCustomRange()
            }
        }
    }

    private fun setupDatePickers() {
        customStartDate.add(Calendar.DAY_OF_YEAR, -7)
        customEndDate.time = Date()

        binding.btnFromDate.text = sdfDate.format(customStartDate.time)
        binding.btnToDate.text = sdfDate.format(customEndDate.time)

        binding.btnFromDate.setOnClickListener {
            showDatePicker(customStartDate) { date ->
                customStartDate = date
                binding.btnFromDate.text = sdfDate.format(date.time)
            }
        }

        binding.btnToDate.setOnClickListener {
            showDatePicker(customEndDate) { date ->
                customEndDate = date
                binding.btnToDate.text = sdfDate.format(date.time)
            }
        }

        binding.btnApplyRange.setOnClickListener {
            applyCustomRange()
        }
    }

    private fun showDatePicker(calendar: Calendar, onDateSet: (Calendar) -> Unit) {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth, 0, 0, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                onDateSet(calendar)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun applyCustomRange() {
        val end = customEndDate.clone() as Calendar
        end.set(Calendar.HOUR_OF_DAY, 23)
        end.set(Calendar.MINUTE, 59)
        end.set(Calendar.SECOND, 59)
        processDataForRange(customStartDate.timeInMillis, end.timeInMillis)
    }

    private fun processDataForRange(startTime: Long, endTime: Long) {
        currentStartTime = startTime
        currentEndTime = endTime

        val startStr = sdfFull.format(Date(startTime))
        val endStr = sdfFull.format(Date(endTime))
        binding.tvDateRangeLabel.text = "Showing data from $startStr to $endStr"

        currentFilteredOrders = allOrders.filter { it.timestamp in startTime..endTime }
        val filteredOrders = currentFilteredOrders
        val currentStats = computeStats(filteredOrders)

        val duration = endTime - startTime
        val prevStart = startTime - duration
        val prevEnd = startTime - 1
        val prevOrders = allOrders.filter { it.timestamp in prevStart..prevEnd }
        val prevStats = computeStats(prevOrders)

        binding.tvFilteredRevenue.text = "PKR ${String.format("%,.0f", currentStats.totalRevenue)}"
        binding.tvTotalOrders.text = currentStats.totalOrders.toString()
        binding.tvCompletedOrders.text = currentStats.completedOrders.toString()
        binding.tvCancelledOrders.text = currentStats.cancelledOrders.toString()
        binding.tvAvgOrderValue.text = "PKR ${String.format("%,.0f", currentStats.avgOrderValue)}"

        val todayStart = getStartOfDay()
        val todayOrders = allOrders.filter { it.timestamp >= todayStart && !it.status.equals("cancelled", true) }
        val todayRevenue = todayOrders.sumOf { it.totalAmount }
        binding.tvTodayRevenue.text = "PKR ${String.format("%,.0f", todayRevenue)}"

        val growth = if (prevStats.totalRevenue > 0)
            ((currentStats.totalRevenue - prevStats.totalRevenue) / prevStats.totalRevenue) * 100
        else 0.0
        val growthFormatted = String.format("%+.1f%%", growth)
        val prevPeriodLabel = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(prevStart)) +
                " – " + SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(prevEnd))
        binding.tvComparison.text = "vs $prevPeriodLabel  $growthFormatted"
        binding.tvComparison.setTextColor(if (growth >= 0) Color.parseColor("#4CAF50") else Color.parseColor("#F44336"))

        setupLineChart(filteredOrders, startTime, endTime)
        setupCategoryChart(filteredOrders)
        binding.tvPaymentAmount.text = "PKR ${String.format("%,.0f", currentStats.totalRevenue)}"
        binding.tvPaymentPercent.text = "100%"
        updateTopProducts(filteredOrders)

        // ========== PEAK TIME DETECTION ==========
        val (bestTime, lowTime) = computePeakTimes(currentFilteredOrders)
        binding.tvBestSellingTime.text = "⏰ Best-selling time: $bestTime"
        binding.tvLowActivity.text = "🐢 Low activity: $lowTime"
    }

    private fun getStartOfDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun computeStats(orders: List<OrderModel>): Stats {
        var totalRev = 0.0
        var completed = 0
        var cancelled = 0
        for (order in orders) {
            if (order.status.equals("cancelled", ignoreCase = true)) {
                cancelled++
            } else {
                totalRev += order.totalAmount
                if (order.status.equals("delivered", ignoreCase = true) ||
                    order.status.equals("completed", ignoreCase = true)) {
                    completed++
                }
            }
        }
        val totalOrders = orders.size
        val avgOrderValue = if (totalOrders - cancelled > 0) totalRev / (totalOrders - cancelled) else 0.0
        return Stats(totalRev, totalOrders, completed, cancelled, avgOrderValue)
    }

    private fun setupLineChart(orders: List<OrderModel>, start: Long, end: Long) {
        val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
        val dailyMap = mutableMapOf<String, Float>()
        val calendar = Calendar.getInstance()

        var current = start
        while (current <= end) {
            calendar.timeInMillis = current
            val dateStr = dateFormat.format(calendar.time)
            dailyMap[dateStr] = 0f
            current += 24 * 60 * 60 * 1000
        }

        for (order in orders) {
            if (order.status.equals("cancelled", ignoreCase = true)) continue
            val dateStr = dateFormat.format(Date(order.timestamp))
            dailyMap[dateStr] = dailyMap.getOrDefault(dateStr, 0f) + order.totalAmount.toFloat()
        }

        val entries = ArrayList<Entry>()
        val labels = ArrayList<String>()
        var index = 0f
        for ((date, revenue) in dailyMap.toSortedMap()) {
            entries.add(Entry(index, revenue))
            labels.add(date)
            index++
        }

        val dataSet = LineDataSet(entries, "Daily Revenue")
        dataSet.color = Color.parseColor("#3E2723")
        dataSet.valueTextColor = Color.BLACK
        dataSet.lineWidth = 3f
        dataSet.circleRadius = 5f
        dataSet.setCircleColor(Color.parseColor("#4CAF50"))
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER

        binding.lineChart.data = LineData(dataSet)
        binding.lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        binding.lineChart.xAxis.granularity = 1f
        binding.lineChart.description.isEnabled = false
        binding.lineChart.axisRight.isEnabled = false
        binding.lineChart.invalidate()
    }

    /**
     * Category mapping based on product names – adjust to your actual products.
     */
    private fun getProductCategory(productName: String): String {
        return when {
            productName.contains("Donut", ignoreCase = true) -> "Donuts"
            productName.contains("Cupcake", ignoreCase = true) -> "Cupcakes"
            productName.contains("Cake", ignoreCase = true) -> "Cakes"
            productName.contains("Coffee", ignoreCase = true) -> "Coffee"
            productName.contains("Tea", ignoreCase = true) -> "Beverages"
            productName.contains("Brownie", ignoreCase = true) -> "Brownies"
            productName.contains("Cookie", ignoreCase = true) -> "Cookies"
            else -> "Others"
        }
    }

    private fun setupCategoryChart(orders: List<OrderModel>) {
        val categoryRevenue = mutableMapOf<String, Double>()

        for (order in orders) {
            if (order.status.equals("cancelled", ignoreCase = true)) continue
            for (item in order.items) {
                val category = getProductCategory(item.name)
                val revenue = item.price * item.quantity
                categoryRevenue[category] = categoryRevenue.getOrDefault(category, 0.0) + revenue
            }
        }

        if (categoryRevenue.isEmpty()) {
            categoryRevenue["No Data"] = 1.0
        }

        val entries = categoryRevenue.map { PieEntry(it.value.toFloat(), it.key) }
        val dataSet = PieDataSet(entries, "Revenue by Category")
        val colors = listOf(
            Color.parseColor("#FF6F00"), Color.parseColor("#1E88E5"),
            Color.parseColor("#43A047"), Color.parseColor("#8E24AA"), Color.parseColor("#FB8C00"),
            Color.parseColor("#D32F2F"), Color.parseColor("#9C27B0")
        )
        dataSet.colors = colors
        dataSet.valueFormatter = PercentFormatter()
        binding.pieChartCategory.data = PieData(dataSet)
        binding.pieChartCategory.description.isEnabled = false
        binding.pieChartCategory.setUsePercentValues(true)
        binding.pieChartCategory.invalidate()
    }

    private fun updateTopProducts(orders: List<OrderModel>) {
        val productMap = mutableMapOf<String, TopProduct>()
        for (order in orders) {
            if (order.status.equals("cancelled", ignoreCase = true)) continue
            for (item in order.items) {
                val existing = productMap[item.productId]
                if (existing != null) {
                    existing.units += item.quantity
                    existing.revenue += item.totalPrice
                } else {
                    productMap[item.productId] = TopProduct(item.name, item.imageUrl, item.quantity, item.totalPrice)
                }
            }
        }
        val topList = productMap.values.sortedByDescending { it.revenue }.take(5)
        (binding.rvTopProducts.adapter as? TopProductAdapter)?.updateList(topList)
    }

    private fun setupRecyclerView() {
        binding.rvTopProducts.layoutManager = LinearLayoutManager(this)
        binding.rvTopProducts.adapter = TopProductAdapter(emptyList())
    }

    // ===================== PDF GENERATION =====================
    private fun generatePdf() {
        if (currentFilteredOrders.isEmpty()) {
            Toast.makeText(this, "No data to generate PDF", Toast.LENGTH_SHORT).show()
            return
        }
        val webView = WebView(this)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                createPdfFromWebView(view!!)
            }
        }
        webView.loadDataWithBaseURL(null, buildHtmlReport(), "text/html", "UTF-8", null)
    }

    private fun buildHtmlReport(): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val startStr = dateFormat.format(Date(currentStartTime))
        val endStr = dateFormat.format(Date(currentEndTime))
        val stats = computeStats(currentFilteredOrders)

        val orderRows = StringBuilder()
        for (order in currentFilteredOrders) {
            val orderDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(order.timestamp))
            orderRows.append("""
                <tr>
                    <td>${order.orderId}</td>
                    <td>$orderDate</td>
                    <td>${order.status}</td>
                    <td>PKR ${order.totalAmount}</td>
                    <td>${order.items.joinToString(", ") { "${it.quantity}x ${it.name}" }}</td>
                </tr>
            """.trimIndent())
        }

        return """
            <html>
            <head>
                <style>
                    body { font-family: sans-serif; padding: 20px; }
                    h1 { color: #3E2723; }
                    h2 { margin-top: 24px; }
                    table { width: 100%; border-collapse: collapse; margin-top: 16px; }
                    th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }
                    th { background-color: #f2f2f2; }
                    .summary { margin: 16px 0; }
                    .summary-item { display: inline-block; margin-right: 24px; margin-bottom: 8px; }
                    .footer { margin-top: 32px; font-size: 12px; color: gray; }
                </style>
            </head>
            <body>
                <h1>📊 Revenue Report</h1>
                <p><strong>Period:</strong> $startStr - $endStr</p>
                
                <div class="summary">
                    <div class="summary-item">💰 Total Revenue: <b>PKR ${stats.totalRevenue}</b></div>
                    <div class="summary-item">📦 Total Orders: <b>${stats.totalOrders}</b></div>
                    <div class="summary-item">✅ Completed: <b>${stats.completedOrders}</b></div>
                    <div class="summary-item">❌ Cancelled: <b>${stats.cancelledOrders}</b></div>
                    <div class="summary-item">📊 Average Order Value: <b>PKR ${stats.avgOrderValue}</b></div>
                </div>
                
                <h2>📋 Order Details</h2>
                <table>
                    <tr><th>Order ID</th><th>Date</th><th>Status</th><th>Amount</th><th>Items</th></tr>
                    $orderRows
                </table>
                
                <div class="footer">Generated on ${Date()}</div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun createPdfFromWebView(webView: WebView) {
        try {
            val printManager = getSystemService(PRINT_SERVICE) as PrintManager
            val printAdapter = webView.createPrintDocumentAdapter("Revenue_Report")
            val jobName = "Revenue_Report_${System.currentTimeMillis()}"
            printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
            Toast.makeText(this, "PDF print dialog opened. Choose 'Save as PDF' to save.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "PDF error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupPdfButton() {
        binding.btnDownloadPDF.setOnClickListener { generatePdf() }
    }

    // ========== PEAK TIME DETECTION LOGIC ==========
    /**
     * Analyzes orders to find:
     * - Best selling time (peak hour range)
     * - Low activity period (hour range or time-of-day label)
     */
    private fun computePeakTimes(orders: List<OrderModel>): Pair<String, String> {
        if (orders.isEmpty()) return Pair("--", "--")

        // Count orders (or revenue) per hour (0-23), excluding cancelled
        val hourRevenue = DoubleArray(24)
        val hourOrderCount = IntArray(24)
        for (order in orders) {
            if (order.status.equals("cancelled", ignoreCase = true)) continue
            val calendar = Calendar.getInstance().apply { timeInMillis = order.timestamp }
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            hourRevenue[hour] += order.totalAmount
            hourOrderCount[hour] += 1
        }

        // Find peak hour (based on revenue)
        var peakHour = 0
        var maxRevenue = 0.0
        for (h in 0..23) {
            if (hourRevenue[h] > maxRevenue) {
                maxRevenue = hourRevenue[h]
                peakHour = h
            }
        }

        // Build best-selling time range: peakHour to peakHour+2 (capped at 23)
        val startHour = peakHour
        val endHour = (peakHour + 2).coerceAtMost(23)
        val bestTime = formatHourRange(startHour, endHour)

        // Find low activity period: hour with fewest orders (skip zero? take min positive)
        var lowHour = 0
        var minOrders = Int.MAX_VALUE
        for (h in 0..23) {
            if (hourOrderCount[h] < minOrders && hourOrderCount[h] > 0) {
                minOrders = hourOrderCount[h]
                lowHour = h
            }
        }
        // If no positive orders (all zero), fallback to earliest hour
        if (minOrders == Int.MAX_VALUE) lowHour = 0

        val lowTime = when (lowHour) {
            in 0..5 -> "Late Night (12 AM – 6 AM)"
            in 6..11 -> "Morning (6 AM – 12 PM)"
            in 12..17 -> "Afternoon (12 PM – 6 PM)"
            else -> "Evening (6 PM – 12 AM)"
        }

        return Pair(bestTime, lowTime)
    }

    private fun formatHourRange(start: Int, end: Int): String {
        val startAmPm = if (start < 12) "${start}AM" else "${if (start == 12) 12 else start - 12}PM"
        val endAmPm = if (end < 12) "${end}AM" else "${if (end == 12) 12 else end - 12}PM"
        return "$startAmPm – $endAmPm"
    }

    // Data classes
    data class Stats(
        val totalRevenue: Double,
        val totalOrders: Int,
        val completedOrders: Int,
        val cancelledOrders: Int,
        val avgOrderValue: Double
    )

    data class TopProduct(val name: String, val imageUrl: String, var units: Int, var revenue: Double)

    inner class TopProductAdapter(private var list: List<TopProduct>) : RecyclerView.Adapter<TopProductAdapter.ViewHolder>() {
        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val img: ImageView = itemView.findViewById(R.id.ivProdImg)
            val name: TextView = itemView.findViewById(R.id.tvProdName)
            val sales: TextView = itemView.findViewById(R.id.tvProdSales)
            val rev: TextView = itemView.findViewById(R.id.tvProdRevenue)
        }

        override fun onCreateViewHolder(parent: ViewGroup, position: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_top_product, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val product = list[position]
            holder.name.text = product.name
            holder.sales.text = "${product.units} units sold"
            holder.rev.text = "PKR ${String.format("%,.0f", product.revenue)}"
            if (product.imageUrl.isNotEmpty()) {
                Glide.with(holder.itemView.context).load(product.imageUrl).into(holder.img)
            }
        }

        override fun getItemCount(): Int = list.size
        fun updateList(newList: List<TopProduct>) {
            list = newList
            notifyDataSetChanged()
        }
    }
}