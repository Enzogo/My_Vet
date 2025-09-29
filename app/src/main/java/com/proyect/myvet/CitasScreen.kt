package com.proyect.myvet

import android.Manifest // Import para el permiso
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager // Import para chequear permisos
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat // Import para chequear permisos
import androidx.navigation.NavController
import java.util.*

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitasScreen(navController: NavController) {
    var nombreMascota by remember { mutableStateOf("") }
    var nombreDueno by remember { mutableStateOf("") }
    var motivoCita by remember { mutableStateOf("") }
    var selectedDateText by remember { mutableStateOf("") }
    var selectedTimeText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    // --- CAMBIO 1: Creamos el "lanzador" de la solicitud de permiso ---
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                Toast.makeText(context, "Permiso de notificaciones concedido", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Permiso de notificaciones denegado", Toast.LENGTH_SHORT).show()
            }
        }
    )

    val datePickerDialog = DatePickerDialog(context, { _, year, month, day ->
        selectedDateText = "$day/${month + 1}/$year"
        calendar.set(year, month, day)
    }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))

    val timePickerDialog = TimePickerDialog(context, { _, hour, minute ->
        selectedTimeText = String.format("%02d:%02d", hour, minute)
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
    }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true)

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Registrar Nueva Cita", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 24.dp))
        OutlinedTextField(value = nombreMascota, onValueChange = { nombreMascota = it }, label = { Text("Nombre de Mascota") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
        OutlinedTextField(value = nombreDueno, onValueChange = { nombreDueno = it }, label = { Text("Nombre de Dueño") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
        OutlinedTextField(value = motivoCita, onValueChange = { motivoCita = it }, label = { Text("Motivo de Cita") }, modifier = Modifier.fillMaxWidth().height(120.dp).padding(bottom = 24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { datePickerDialog.show() }) { Text(if (selectedDateText.isEmpty()) "Seleccionar Fecha" else selectedDateText) }
            Button(onClick = { timePickerDialog.show() }) { Text(if (selectedTimeText.isEmpty()) "Seleccionar Hora" else selectedTimeText) }
        }
        Spacer(Modifier.height(32.dp))

        Button(
            onClick = {
                if (selectedDateText.isEmpty() || selectedTimeText.isEmpty()) {
                    Toast.makeText(context, "Debes seleccionar fecha y hora", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                // --- CAMBIO 2: Lógica de permisos actualizada dentro del botón ---
                // Solo pedimos permiso de notificación si es Android 13 o superior
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Verificamos si YA tenemos el permiso
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                        // Si ya lo tenemos, programamos la notificación como antes
                        scheduleExactAlarm(context, calendar.timeInMillis, nombreMascota, nombreDueno, motivoCita, navController)
                    } else {
                        // Si NO lo tenemos, lanzamos la solicitud de permiso
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    // Para versiones de Android más antiguas, programamos directamente
                    scheduleExactAlarm(context, calendar.timeInMillis, nombreMascota, nombreDueno, motivoCita, navController)
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Guardar y Programar Recordatorio", fontSize = 18.sp)
        }
    }
}


// --- CAMBIO 3: Renombramos la función y le pasamos más parámetros ---
@SuppressLint("ScheduleExactAlarm")
private fun scheduleExactAlarm(context: Context, timeInMillis: Long, mascota: String, dueno: String, motivo: String, navController: NavController) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    // Verificamos el permiso para alarmas en Android 12+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (!alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(context, "Por favor, otorga el permiso para programar alarmas", Toast.LENGTH_LONG).show()
            Intent().also { intent ->
                intent.action = Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                context.startActivity(intent)
            }
            return // Detenemos la función si no hay permiso
        }
    }

    val intent = Intent(context, Notificacion::class.java).apply {
        putExtra("MASCOTA_NOMBRE", mascota)
        putExtra("MOTIVO_CITA", motivo)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        (System.currentTimeMillis() % 10000).toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)

    // Mostramos confirmación y navegamos SÓLO si la alarma se programó
    Toast.makeText(context, "Cita Guardada Exitosamente", Toast.LENGTH_SHORT).show()
    navController.navigate(NavigationItem.Home.route) {
        popUpTo(NavigationItem.Home.route) { inclusive = true }
        launchSingleTop = true
    }
}