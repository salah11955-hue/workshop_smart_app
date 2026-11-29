package com.workshop.smartapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.workshop.smartapp.data.WorkshopDatabase
import com.workshop.smartapp.data.VehicleRecord
import com.workshop.smartapp.data.VisitRecord
import com.workshop.smartapp.model.Customer
import com.workshop.smartapp.model.Diagnostic
import com.workshop.smartapp.model.Invoice

@Composable
fun ReceptionPage(
    database: WorkshopDatabase,
    customers: List<Customer>
) {
    var customerQuery by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var selectedVehicle by remember { mutableStateOf<VehicleRecord?>(null) }

    var odometer by remember { mutableStateOf("") }
    var complaint by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var wipQuery by remember { mutableStateOf("") }
    var searchedVisit by remember { mutableStateOf<VisitRecord?>(null) }
    var createdVisit by remember { mutableStateOf<VisitRecord?>(null) }

    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val filteredCustomers = remember(customers, customerQuery) {
        val query = customerQuery.trim()

        if (query.isBlank()) {
            emptyList()
        } else {
            customers.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.phone.contains(query, ignoreCase = true) ||
                    it.car.contains(query, ignoreCase = true) ||
                    it.plate.contains(query, ignoreCase = true)
            }
        }
    }

    val vehicles = remember(selectedCustomer?.id, refreshKey) {
        selectedCustomer?.let {
            database.vehicles(it.id)
        } ?: emptyList()
    }

    val visits = remember(selectedCustomer?.id, refreshKey) {
        selectedCustomer?.let {
            database.visits(it.id)
        } ?: emptyList()
    }

    val workOrderReports = remember(searchedVisit?.id, refreshKey) {
        searchedVisit?.let { visit ->
            database.diagnostics().filter {
                it.wipNo.equals(visit.wipNo, ignoreCase = true)
            }
        } ?: emptyList()
    }

    val workOrderInvoices = remember(searchedVisit?.id, refreshKey) {
        searchedVisit?.let { visit ->
            database.invoices().filter {
                it.wipNo.equals(visit.wipNo, ignoreCase = true)
            }
        } ?: emptyList()
    }

    val workOrderCustomer = remember(searchedVisit?.customerId, customers) {
        searchedVisit?.let { visit ->
            customers.firstOrNull {
                it.id == visit.customerId
            }
        }
    }

    val workOrderVehicle = remember(searchedVisit?.id, refreshKey) {
        searchedVisit?.let { visit ->
            database.vehicles(visit.customerId)
                .firstOrNull {
                    it.id == visit.vehicleId
                }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            "استقبال سيارة جديدة",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            "ابحث عن العميل أولاً، ثم اختر السيارة لفتح أمر العمل.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = customerQuery,
            onValueChange = {
                customerQuery = it
                selectedCustomer = null
                selectedVehicle = null
                createdVisit = null
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("بحث عن العميل بالاسم أو الهاتف أو السيارة أو اللوحة")
            },
            singleLine = true
        )

        if (customerQuery.isNotBlank() && selectedCustomer == null) {
            Spacer(Modifier.height(8.dp))

            if (filteredCustomers.isEmpty()) {
                Text(
                    "لا توجد نتائج مطابقة. سجّل العميل أولاً من صفحة العملاء.",
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                filteredCustomers.take(10).forEach { customer ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable {
                                selectedCustomer = customer
                                selectedVehicle = null
                                createdVisit = null
                                searchedVisit = null
                                error = null
                            }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                customer.name,
                                fontWeight = FontWeight.Bold
                            )
                            Text("الهاتف: ${customer.phone}")

                            if (customer.car.isNotBlank()) {
                                Text("السيارة: ${customer.car}")
                            }

                            if (customer.plate.isNotBlank()) {
                                Text("اللوحة: ${customer.plate}")
                            }
                        }
                    }
                }
            }
        }

        selectedCustomer?.let { customer ->
            Spacer(Modifier.height(12.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "العميل المختار",
                        fontWeight = FontWeight.Bold
                    )
                    Text(customer.name)
                    Text("الهاتف: ${customer.phone}")

                    TextButton(
                        onClick = {
                            selectedCustomer = null
                            selectedVehicle = null
                            createdVisit = null
                        }
                    ) {
                        Text("تغيير العميل")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "اختر السيارة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (vehicles.isEmpty()) {
                Text(
                    "لا توجد سيارة مسجلة لهذا العميل. أضف السيارة من صفحة العملاء والمركبات أولاً.",
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                vehicles.forEach { vehicle ->
                    val isSelected = selectedVehicle?.id == vehicle.id

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                selectedVehicle = vehicle
                                createdVisit = null
                                error = null
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                vehicle.makeModel,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "اللوحة: ${vehicle.plate.ifBlank { "غير مسجلة" }}"
                            )

                            if (vehicle.vin.isNotBlank()) {
                                Text("VIN: ${vehicle.vin}")
                            }

                            if (vehicle.year.isNotBlank()) {
                                Text("السنة: ${vehicle.year}")
                            }

                            if (isSelected) {
                                Text(
                                    "تم اختيار هذه السيارة",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (selectedVehicle != null) {
                Spacer(Modifier.height(12.dp))

                Text(
                    "بيانات الاستقبال",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = odometer,
                    onValueChange = {
                        odometer = it.filter { char -> char.isDigit() }
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("قراءة العداد بالكيلومتر")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = complaint,
                    onValueChange = {
                        complaint = it
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    label = {
                        Text("شكوى العميل / العطل")
                    },
                    minLines = 3
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    label = {
                        Text("ملاحظات الاستقبال")
                    },
                    minLines = 2
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        error = null
                        createdVisit = null

                        val meter = odometer.toLongOrNull()

                        when {
                            meter == null -> {
                                error = "أدخل قراءة عداد صحيحة"
                            }

                            complaint.isBlank() -> {
                                error = "اكتب شكوى العميل أو سبب الزيارة"
                            }

                            else -> {
                                try {
                                    val visitId = database.addVisit(
                                        customerId = customer.id,
                                        vehicleId = selectedVehicle!!.id,
                                        odometer = meter,
                                        complaint = complaint.trim(),
                                        notes = notes.trim()
                                    )

                                    createdVisit = database
                                        .visits(customer.id)
                                        .firstOrNull {
                                            it.id == visitId
                                        }

                                    refreshKey++

                                    if (createdVisit == null) {
                                        message =
                                            "تم فتح أمر العمل، لكن تعذر عرض رقمه الآن. ابحث عنه من خانة WIP."
                                    } else {
                                        odometer = ""
                                        complaint = ""
                                        notes = ""
                                    }
                                } catch (e: Exception) {
                                    error =
                                        "تعذر فتح أمر العمل: ${e.localizedMessage ?: "خطأ غير معروف"}"
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedVehicle != null
                ) {
                    Text("فتح أمر العمل")
                }
            }

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error
                )
            }

            createdVisit?.let { visit ->
                Spacer(Modifier.height(14.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "تم فتح أمر العمل بنجاح",
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            visit.wipNo,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text("رقم الزيارة: ${visit.id}")
                        Text("العميل: ${customer.name}")
                        Text("السيارة: ${selectedVehicle?.makeModel.orEmpty()}")
                        Text("العداد: ${visit.odometer} كم")
                        Text("الحالة: ${visit.status}")
                        Text("التاريخ: ${visit.date}")

                        TextButton(
                            onClick = {
                                searchedVisit = visit
                                wipQuery = visit.wipNo
                            }
                        ) {
                            Text("فتح ملف أمر العمل")
                        }
                    }
                }
            }

            if (visits.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))

                Text(
                    "سجل زيارات العميل",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                visits.forEach { visit ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                searchedVisit = visit
                                wipQuery = visit.wipNo
                            }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                visit.wipNo,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("الشكوى: ${visit.complaint}")
                            Text("العداد: ${visit.odometer} كم")
                            Text("الحالة: ${visit.status}")
                            Text("التاريخ: ${visit.date}")

                            Text(
                                "اضغط لفتح ملف أمر العمل",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 18.dp))

        Text(
            "البحث عن أمر عمل سابق",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = wipQuery,
            onValueChange = {
                wipQuery = it.uppercase()
                searchedVisit = null
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("رقم أمر العمل، مثال WIP-000125")
            },
            singleLine = true
        )

        Button(
            onClick = {
                searchedVisit = if (wipQuery.isBlank()) {
                    null
                } else {
                    database.visitByWip(wipQuery.trim())
                }

                message = when {
                    wipQuery.isBlank() -> "أدخل رقم WIP للبحث"
                    searchedVisit == null -> "لم يتم العثور على أمر العمل"
                    else -> null
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Text("بحث عن أمر العمل")
        }

        searchedVisit?.let { visit ->
            Spacer(Modifier.height(12.dp))

            WorkOrderDetailsCard(
                visit = visit,
                customer = workOrderCustomer,
                vehicle = workOrderVehicle,
                reports = workOrderReports,
                invoices = workOrderInvoices
            )
        }

        message?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun WorkOrderDetailsCard(
    visit: VisitRecord,
    customer: Customer?,
    vehicle: VehicleRecord?,
    reports: List<Diagnostic>,
    invoices: List<Invoice>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                "ملف أمر العمل",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                visit.wipNo,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider(Modifier.padding(vertical = 10.dp))

            Text(
                "بيانات العميل",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text("الاسم: ${customer?.name ?: "غير متاح"}")
            Text("الهاتف: ${customer?.phone ?: "غير متاح"}")

            Spacer(Modifier.height(10.dp))

            Text(
                "بيانات المركبة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text("السيارة: ${vehicle?.makeModel ?: "غير متاحة"}")
            Text(
                "اللوحة: ${
                    vehicle?.plate?.ifBlank { "غير مسجلة" } ?: "غير متاحة"
                }"
            )

            if (!vehicle?.vin.isNullOrBlank()) {
                Text("رقم الهيكل: ${vehicle?.vin}")
            }

            if (!vehicle?.year.isNullOrBlank()) {
                Text("سنة الصنع: ${vehicle?.year}")
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "بيانات الاستقبال",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text("قراءة العداد: ${visit.odometer} كم")
            Text("الشكوى: ${visit.complaint}")
            Text("ملاحظات الاستقبال: ${visit.notes.ifBlank { "لا توجد" }}")
            Text("الحالة: ${visit.status}")
            Text("تاريخ فتح الأمر: ${visit.date}")

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "تقارير الفحص المرتبطة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    reports.size.toString(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (reports.isEmpty()) {
                Text(
                    "لا توجد تقارير فحص مرتبطة بأمر العمل حتى الآن.",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reports.forEachIndexed { index, report ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "تقرير فحص ${index + 1}",
                                fontWeight = FontWeight.Bold
                            )
                            Text("النظام: ${report.system}")
                            Text("أكواد DTC: ${report.codes.ifBlank { "لا توجد" }}")
                            Text("ملاحظات الفني: ${report.notes.ifBlank { "لا توجد" }}")
                            Text("التاريخ: ${report.date}")
                        }
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            Text(
                "الفواتير المرتبطة بأمر العمل",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (invoices.isEmpty()) {
                Text(
                    "لا توجد فواتير مرتبطة بهذا الأمر حتى الآن.",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                invoices.forEach { invoice ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "فاتورة #${invoice.id}",
                                fontWeight = FontWeight.Bold
                            )
                            Text("الأعمال: ${invoice.details}")
                            Text("قطع الغيار: ${invoice.parts} ريال")
                            Text("أجور اليد: ${invoice.labor} ريال")
                            Text(
                                "الإجمالي: ${invoice.total} ريال",
                                fontWeight = FontWeight.Bold
                            )
                            Text("التاريخ: ${invoice.date}")
                        }
                    }
                }

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                Text(
                    "إجمالي فواتير أمر العمل: ${
                        invoices.sumOf { it.total }
                    } ريال",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "رقم الزيارة الداخلي: ${visit.id}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
