package com.proyect.myvet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.proyect.myvet.ui.theme.MyVetTheme

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            NavigationBar {
                listOf(NavigationItem.Home, NavigationItem.Citas, NavigationItem.Historial, NavigationItem.Perfil).forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        // decimos al Composable 'Icon' que use el ID del recurso
                        icon = { Icon(painter = painterResource(id = item.icon), contentDescription = item.title) },
                        label = { Text(item.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController, startDestination = NavigationItem.Home.route, Modifier.padding(innerPadding)) {
            composable(NavigationItem.Home.route) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Bienvenido A My Vet") }
            }
            composable(NavigationItem.Citas.route) {
                CitasScreen(navController = navController)
            }
            composable(NavigationItem.Historial.route) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Pantalla de Historial") }
            }
            composable(NavigationItem.Perfil.route) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Pantalla de Perfil") }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun VistaInicial() {
    MyVetTheme {
        MainScreen()
    }
}