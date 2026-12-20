package com.billchill.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billchill.core.Household
import com.billchill.core.Schemes
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.Color
import com.billchill.core.clock

/** First run: the family's own numbers, from their bill and their meter. */
@Composable
fun SetupScreen(go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val m = AppModel
    var scheme by remember { mutableStateOf(if (m.isSample || !m.setupDone) Schemes.KARNATAKA else m.scheme) }
    var limit by remember { mutableStateOf(if (m.isSample || !m.setupDone) "%.0f".format(scheme.defaultLimit) else "%.0f".format(m.limitUnits)) }
    var cycle by remember { mutableStateOf(scheme.cycleDays.toString()) }
    var bill by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("") }
    var now by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf("") }
    var off by remember { mutableStateOf("") }
    var bed by remember { mutableStateOf(clock(m.bedtime)) }
    var price by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    @Composable
    fun field(label: String, value: String, onChange: (String) -> Unit, hint: String, number: Boolean = true) = OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, placeholder = { Text(hint) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth(),
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Label("Set up your home")
        Title("Your bill and your meter")
        Text("Everything stays on this phone. You can change it later in Settings.", color = Grey, fontSize = 13.sp)

        Label("Where you live")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Schemes.all.forEach { sc ->
                FilterChip(selected = sc == scheme, onClick = {
                    scheme = sc; limit = "%.0f".format(sc.defaultLimit); cycle = sc.cycleDays.toString()
                }, label = { Text(sc.name.substringBefore(" ·")) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Ink, selectedLabelColor = Color.White))
            }
        }
        Text(scheme.note, color = Grey, fontSize = 13.sp)
        scheme.sources.forEach { Text("Source: ${it.what}", color = Grey, fontSize = 11.sp) }
        if (scheme == Schemes.OTHER) field("Billing cycle (days)", cycle, { cycle = it }, "30 or 60")
        field(if (scheme == Schemes.KARNATAKA) "Free units this month (on your bill)" else "Units to stay under this cycle", limit, { limit = it }, "%.0f".format(scheme.defaultLimit))
        if (scheme != Schemes.TAMIL_NADU) field("Price per unit above it (₹), optional", price, { price = it }, "from your bill, to see rupees")
        field("Meter reading on your last bill (kWh)", bill, { bill = it }, "e.g. 12000")
        field("Days since that reading was taken", days, { days = it }, if (scheme.cycleDays == 60) "e.g. 40" else "e.g. 13")
        field("Meter reading now (kWh), optional", now, { now = it }, "read the meter, or scan it later")
        Label("Your usual AC night")
        field("Temperature (°C)", temp, { temp = it }, "e.g. 18")
        field("Switch-off time", off, { off = it }, "e.g. 06:30", number = false)
        field("Bedtime", bed, { bed = it }, "e.g. 23:00", number = false)
        error?.let { Text(it, color = Over, fontSize = 14.sp) }

        Button(
            onClick = {
                val c = cycle.toIntOrNull()?.takeIf { it in 7..92 }
                val l = limit.toDoubleOrNull(); val b = bill.toDoubleOrNull(); val d = days.toIntOrNull()
                val n = now.trim().ifEmpty { null }?.toDoubleOrNull()
                val t = temp.toIntOrNull(); val o = Household.parseClock(off); val bt = Household.parseClock(bed)
                error = when {
                    c == null -> "Enter the billing cycle in days, 7 to 92."
                    l == null || l <= 0 -> "Enter the units to stay under, for example ${"%.0f".format(scheme.defaultLimit)}."
                    b == null || b < 0 -> "Enter the meter reading printed on your last bill."
                    d == null || d !in 0 until c -> "Enter how many days ago the bill reading was taken (0 to ${c - 1})."
                    now.isNotBlank() && n == null -> "The reading now should be a number, or leave it empty."
                    n != null && n < b -> "The reading now is lower than the bill's reading. Check both."
                    t == null || t !in 16..30 -> "Enter the temperature you usually set, 16 to 30."
                    o == null -> "Enter the switch-off time like 06:30."
                    bt == null -> "Enter bedtime like 23:00."
                    else -> null
                }
                if (error == null) {
                    m.setup(scheme, c!!, l!!, b!!, d!!, n, t!!, o!!, bt!!)
                    m.pricePerUnit = if (scheme == Schemes.TAMIL_NADU) null else price.toDoubleOrNull()?.takeIf { it > 0 }
                    m.save(ctx); go(Screen.Home)
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = Ink),
        ) { Text("Start") }
        OutlinedButton(onClick = { m.loadSample(); m.save(ctx); go(Screen.Home) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Try with a sample home", color = Ink)
        }
        Text("The sample home is made up: a Gruha Jyothi home on day 18 of 30, 90 of 200 free units used, a 1500 W AC at 18°C until 06:30.", color = Grey, fontSize = 12.sp)
    }
}
