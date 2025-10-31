package com.example.practica_001

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.practica_001.ui.theme.Practica_001Theme
import java.text.NumberFormat
import java.util.Locale

/*
 * Estructura de Datos
 * Definidos para guardar los resultados del cálculo.
 */
data class SalarioResultados(
    val salarioBruto: Double,
    val salarioNeto: Double,
    val irpf: Double,
    val deducciones: Double,
    val irpfPorcentaje: String
)

/*
 * Enumeración de Pantallas
 * Estados de navegación de la aplicación.
 */
enum class Screen {
    INICIO,
    FORMULARIO,
    RESULTADO
}

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Practica_001Theme {

                // --- ESTADOS DE LA APP ---
                var currentScreen by remember { mutableStateOf(Screen.INICIO) }
                var results by remember { mutableStateOf<SalarioResultados?>(null) }
                val formState = remember { FormularioState() }

                val title = when (currentScreen) {
                    Screen.INICIO -> "Bienvenido"
                    Screen.FORMULARIO -> "Calculadora"
                    Screen.RESULTADO -> "Resultados"
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = { Text("QHA_Practica_001") }, // Título fijo de la app
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                ) { paddingValues ->

                    Box(modifier = Modifier.padding(paddingValues)) {

                        when (currentScreen) {
                            Screen.INICIO -> {
                                PantallaInicio(
                                    onComenzar = {
                                        currentScreen = Screen.FORMULARIO
                                    }
                                )
                            }

                            Screen.FORMULARIO -> {
                                Formulario(
                                    state = formState,
                                    onCalculate = { calculatedResults ->
                                        results = calculatedResults
                                        currentScreen = Screen.RESULTADO
                                    }
                                )
                            }

                            Screen.RESULTADO -> {
                                ResultadoPantalla(
                                    results = results!!, // Es seguro usar !! aquí
                                    onBack = {
                                        results = null
                                        currentScreen = Screen.FORMULARIO
                                        formState.reset()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/*
 * Clase que guarda todos las variables del formulario
 * Contiene la lógica de cálculo.
 */
class FormularioState {
    var salario by mutableStateOf("")
    var edad by mutableStateOf("")
    var hijos by mutableStateOf("")

    val estadoSituacion = listOf("Soltero/a", "Casado/a", "Divorciado/a", "Viudo/a")
    val opcionesPago = listOf("12 pagas", "14 pagas")
    val discapacidadOpciones =
        listOf("Sin discapacidad", "Menor al 33%", "Entre 33% y 65%", "Mayor al 65%")
    val grupoProfesional = listOf(
        "Grupo 1: Ingenieros y Licenciados",
        "Grupo 2: Ing. Técnicos y Ayudantes",
        "Grupo 3: Jefes Administrativos",
        "Grupo 4: Auxiliares"
    )

    var estadoCivil by mutableStateOf(estadoSituacion[0])
    var pagas by mutableStateOf(opcionesPago[0])
    var discapacidad by mutableStateOf(discapacidadOpciones[0])
    var grupo by mutableStateOf(grupoProfesional[0])

    /*
     * Lógica de Cálculo
     * FUENTES SACADAS DE INTERNET:
     * - 'deduccionPorcentaje = 0.0645' (6.45%): Simula las aportaciones
     * generales a la Seguridad Social (Contingencias Comunes, Desempleo, etc.).
     *
     * - 'irpfPorcentaje = 0.19' (19%): Simula el tramo de IRPF más bajo.
     *
     * - Las reducciones por hijos (-0.02) y estado civil (-0.015) son
     * valores de simulación y no representan los cálculos fiscales reales,
     * que son mucho más complejos (basados en mínimos personales y familiares).
     *
     * - 'irpfPorcentaje < 0.05': Establece un suelo mínimo de IRPF del 5%.
     */
    fun calculate(): SalarioResultados {
        val salarioBruto = salario.toDoubleOrNull() ?: 0.0
        val edad = edad.toIntOrNull() ?: 0
        val hijos = hijos.toIntOrNull() ?: 0

        val deduccionPorcentaje = 0.0645
        val deduccionCantidad = salarioBruto * deduccionPorcentaje

        var irpfPorcentaje = 0.19
        if (hijos > 0) irpfPorcentaje -= 0.02
        if (estadoCivil == "Casado/a") irpfPorcentaje -= 0.015
        if (irpfPorcentaje < 0.05) irpfPorcentaje = 0.05

        val irpfCantidad = salarioBruto * irpfPorcentaje
        val salarioNeto = salarioBruto - deduccionCantidad - irpfCantidad
        val porcentaje = String.format(Locale.US, "%.2f%%", irpfPorcentaje * 100)

        return SalarioResultados(
            salarioBruto = salarioBruto,
            salarioNeto = salarioNeto,
            irpf = irpfCantidad,
            deducciones = deduccionCantidad,
            irpfPorcentaje = porcentaje
        )
    }

    fun reset() {
        salario = ""
        edad = ""
        hijos = ""
        estadoCivil = estadoSituacion[0]
        pagas = opcionesPago[0]
        discapacidad = discapacidadOpciones[0]
        grupo = grupoProfesional[0]
    }
}

// --- PANTALLAS (COMPOSABLES) ---
 // Pantalla de Inicio

@Composable
fun PantallaInicio(
    onComenzar: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Practica_001 Progamacion multimedia y dispositivos móviles",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Por: Aitor Quilez Herrero",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { onComenzar() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Comenzar Simulación")
        }
    }
}


 //PANTALLA DE FORMULARIO
 //Pongo scroll vertical para evitar que el teclado oculte el contenido.

@Composable
fun Formulario(
    state: FormularioState,
    onCalculate: (SalarioResultados) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()), // Re-añadido para el teclado
        verticalArrangement = Arrangement.spacedBy(16.dp)

    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = state.salario,
                    onValueChange = { state.salario = it },
                    label = { Text("Salario Bruto Anual (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                CustomDropdownMenu(
                    label = "Número de Pagas",
                    options = state.opcionesPago,
                    selectedOption = state.pagas,
                    onOptionSelected = { state.pagas = it }
                )
                CustomDropdownMenu(
                    label = "Grupo profesional",
                    options = state.grupoProfesional,
                    selectedOption = state.grupo,
                    onOptionSelected = { state.grupo = it }
                )
                OutlinedTextField(
                    value = state.edad,
                    onValueChange = { state.edad = it },
                    label = { Text("Edad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.hijos,
                    onValueChange = { state.hijos = it },
                    label = { Text("Número de Hijos") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                CustomDropdownMenu(
                    label = "Estado Civil",
                    options = state.estadoSituacion,
                    selectedOption = state.estadoCivil,
                    onOptionSelected = { state.estadoCivil = it }
                )

                CustomDropdownMenu(
                    label = "Grado de discapacidad",
                    options = state.discapacidadOpciones,
                    selectedOption = state.discapacidad,
                    onOptionSelected = { state.discapacidad = it }
                )

            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val finalResults = state.calculate()
                onCalculate(finalResults)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Calcular Simulación")
        }
    }
}

 //PANTALLA DE RESULTADOS
 //Muestra el desglose del salario (Bruto, Deducciones, IRPF y Neto).
 //Recibe el objeto 'SalarioResultados' y una función 'onBack'.
@Composable
fun ResultadoPantalla(
    results: SalarioResultados,
    onBack: () -> Unit
) {

    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "ES"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        ResultRow(
            label = "Salario Bruto Anual: ",
            amount = currencyFormat.format(results.salarioBruto)
        )

        Spacer(modifier = Modifier.height(16.dp))

        ResultRow(
            label = "Deducciones (S.S.): ",
            amount = "${currencyFormat.format(results.deducciones * -1)}",
            color = Color(0xFFE65100) // Naranja
        )

        Spacer(modifier = Modifier.height(16.dp))

        ResultRow(
            label = "Retención IRPF:",
            amount = "${currencyFormat.format(results.irpf * -1)} (${results.irpfPorcentaje})",
            color = Color(0xFFB71C1C) // Rojo
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp)) // Línea separadora

        ResultRow(
            label = "Salario Neto Anual:",
            amount = currencyFormat.format(results.salarioNeto),
            color = Color(0xFF1B5E20), // Verde
            isBold = true,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { onBack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver")
        }
    }
}


// --- COMPONENTES DE UI REUTILIZABLES ---

/*
 * Fila de Resultado
 */
@Composable
fun ResultRow(
    label: String,
    amount: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    isBold: Boolean = false,
    style: TextStyle = MaterialTheme.typography.bodyLarge
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = style,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = amount,
            style = style,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}


 // Menú Desplegable Personalizado

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDropdownMenu(
    label: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

// --- PREVIEWS ---
// Funciones solo usadas para la vista previa en Android Studio.

@Preview(showBackground = true)
@Composable
fun PantallaInicioPreview() {
    Practica_001Theme {
        PantallaInicio(onComenzar = {})
    }
}

@Preview(showBackground = true)
@Composable
fun FormularioPreview() {
    Practica_001Theme {
        Formulario(
            state = remember { FormularioState() },
            onCalculate = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ResultadoPantallaPreview() {
    Practica_001Theme {
        val dummyResults = SalarioResultados(
            salarioBruto = 30000.0,
            salarioNeto = 22000.0,
            irpf = 5000.0,
            deducciones = 3000.0,
            irpfPorcentaje = "16.67%"
        )
        ResultadoPantalla(
            results = dummyResults,
            onBack = {}
        )
    }
}