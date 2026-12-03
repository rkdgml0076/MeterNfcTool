package com.example.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplication.nfc.A101Command
import com.example.myapplication.nfc.A102Command
import com.example.myapplication.nfc.A103Command
import com.example.myapplication.nfc.A105Command
import com.example.myapplication.nfc.A107Command
import com.example.myapplication.nfc.A109Command
import com.example.myapplication.nfc.A111Command
import com.example.myapplication.nfc.A113Command
import com.example.myapplication.nfc.NfcWriteState
import com.example.myapplication.ui.theme.MyApplicationTheme

enum class CommandType(val title: String, val prefix: String) {
    NFC_START("NFC 모드 진입 (A101)", "A101"),
    NFC_EXIT("NFC 모드 종료 (A102)", "A102"),
    METER_NUMBER("계량기 번호 설정 (A103)", "A103"),
    METER_VALUE("검침 값 설정 (A105)", "A105"),
    REPORT_CYCLE("검침 주기 설정 (A107)", "A107"),
    REBUILD_ALL("단말기 초기화 (A109)", "A109"),
    DEV_RESET("단말기 재부팅 (A111)", "A111"),
    CALIBRATION("보정값 설정 (A113)", "A113"),
    NFC_READ("NFC 태그 읽기", "READ");

    fun visibleTitle(showCommand: Boolean): String {
        return if (showCommand) title else title.substringBefore(" (")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterSettingScreen(
    integerPart: String,
    decimalPart: String,
    singleValue: String,
    meterValue: String,
    calibrationValue: String,
    calibrationPositive: Boolean,
    writeState: NfcWriteState,
    nfcAvailable: Boolean,
    nfcEnabled: Boolean,
    showConfirmDialog: Boolean,
    isNfcSessionActive: Boolean = false, // 👈 추가된 세션 상태
    onIntegerChange: (String) -> Unit,
    onDecimalChange: (String) -> Unit,
    onSingleValueChange: (String) -> Unit,
    onMeterValueChange: (String) -> Unit,
    onCalibrationChange: (String) -> Unit,
    onCalibrationPositiveChange: (Boolean) -> Unit,
    onCommandTypeChange: (CommandType) -> Unit = {},
    onWriteClick: (commandType: CommandType, payload: String) -> Unit,
    onConfirmWrite: (commandType: CommandType, payload: String) -> Unit,
    onDismissConfirm: () -> Unit,
    onCancelWrite: () -> Unit = {},
    isReadSession: Boolean = false,
    showFingerprintHint: Boolean = false,
    isAdmin: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var selectedTypeName by rememberSaveable { mutableStateOf(CommandType.NFC_START.name) }
    var expanded by remember { mutableStateOf(false) }

    // Write 메뉴는 A101 성공 후에만 열린다. Read는 시작 시점과 A102 이후에도 고를 수 있다.
    val availableCommands = if (isNfcSessionActive) {
        CommandType.entries
    } else {
        listOf(CommandType.NFC_START, CommandType.NFC_EXIT, CommandType.NFC_READ)
    }

    // 세션이 종료되어 현재 선택 메뉴가 숨겨지면 A101로 되돌림
    if (CommandType.valueOf(selectedTypeName) !in availableCommands) {
        selectedTypeName = CommandType.NFC_START.name
    }
    val selectedType = CommandType.valueOf(selectedTypeName)

    val isValid = when (selectedType) {
        CommandType.NFC_START -> A101Command.isValid()
        CommandType.NFC_EXIT -> A102Command.isValid()
        CommandType.METER_NUMBER -> A103Command.isValid(integerPart, decimalPart)
        CommandType.METER_VALUE -> A105Command.isValid(meterValue)
        CommandType.REPORT_CYCLE -> A107Command.isValid(singleValue)
        CommandType.REBUILD_ALL -> A109Command.isValid()
        CommandType.DEV_RESET -> A111Command.isValid()
        CommandType.CALIBRATION -> A113Command.isValid(calibrationValue, calibrationPositive, meterValue)
        CommandType.NFC_READ -> true
    }

    val displayValue = when (selectedType) {
        CommandType.NFC_START -> A101Command.formatDisplay()
        CommandType.NFC_EXIT -> A102Command.formatDisplay()
        CommandType.METER_NUMBER -> if (isValid) A103Command.formatDisplay(integerPart, decimalPart) else "--"
        CommandType.METER_VALUE -> if (isValid) A105Command.formatDisplay(meterValue) else "--"
        CommandType.REPORT_CYCLE -> if (isValid) A107Command.formatDisplay(singleValue) else "--"
        CommandType.REBUILD_ALL -> A109Command.formatDisplay()
        CommandType.DEV_RESET -> A111Command.formatDisplay()
        CommandType.CALIBRATION -> A113Command.formatDisplay(calibrationValue, calibrationPositive)
        CommandType.NFC_READ -> when {
            writeState is NfcWriteState.Success && writeState.isRead -> writeState.displayValue
            writeState is NfcWriteState.AwaitingTag ||
                (writeState is NfcWriteState.Writing && isReadSession) -> "대기 중"
            else -> "--"
        }
    }

    val command = when (selectedType) {
        CommandType.NFC_START -> A101Command.formatPayload()
        CommandType.NFC_EXIT -> A102Command.formatPayload()
        CommandType.METER_NUMBER -> if (isValid) A103Command.formatPayload(integerPart, decimalPart) else "A103--------"
        CommandType.METER_VALUE -> if (isValid) A105Command.formatPayload(meterValue) else "A105--------"
        CommandType.REPORT_CYCLE -> if (isValid) A107Command.formatPayload(singleValue) else "A107--"
        CommandType.REBUILD_ALL -> A109Command.formatPayload()
        CommandType.DEV_RESET -> A111Command.formatPayload()
        CommandType.CALIBRATION -> A113Command.formatPayload(calibrationValue, calibrationPositive)
        CommandType.NFC_READ -> "READ"
    }

    val isReadCommand = selectedType == CommandType.NFC_READ
    val inputEnabled = writeState !is NfcWriteState.AwaitingTag && writeState !is NfcWriteState.Writing
    val canWrite = nfcAvailable && nfcEnabled && isValid && inputEnabled

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("계량기 NFC 설정") }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (showFingerprintHint) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Text(
                        modifier = Modifier.padding(16.dp),
                        text = "다음 실행부터는 로그인 화면에서 지문으로 로그인할 수 있습니다. 이 휴대폰에 등록된 지문을 사용합니다.",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    readOnly = true,
                    value = selectedType.visibleTitle(isAdmin),
                    onValueChange = {},
                    label = { Text("설정 메뉴 선택") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    availableCommands.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.visibleTitle(isAdmin)) },
                            onClick = {
                                if (type != selectedType) {
                                    onCommandTypeChange(type)
                                }
                                selectedTypeName = type.name
                                expanded = false
                            }
                        )
                    }
                }
            }

            if (!nfcAvailable) {
                StatusCard(
                    message = "이 기기는 NFC를 지원하지 않습니다.",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            } else if (!nfcEnabled) {
                StatusCard(
                    message = "NFC가 꺼져 있습니다. 설정에서 NFC를 켜주세요.",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            // 입력 UI 분기
            when (selectedType) {
                CommandType.METER_NUMBER -> {
                    Text(
                        text = "계량기 번호 입력",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = integerPart,
                            onValueChange = { value ->
                                if (value.length <= 2 && value.all { it.isDigit() }) {
                                    onIntegerChange(value)
                                }
                            },
                            enabled = inputEnabled,
                            label = { Text("검정 연도") },
                            placeholder = { Text("12") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )

                        Text(
                            text = "-",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = decimalPart,
                            onValueChange = { value ->
                                if (value.length <= 6 && value.all { it.isDigit() }) {
                                    onDecimalChange(value)
                                }
                            },
                            enabled = inputEnabled,
                            label = { Text("계량기 번호 6자리") },
                            placeholder = { Text("345678") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                }
                CommandType.METER_VALUE -> {
                    Text(
                        text = "검침 값 입력 (8자리)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = meterValue,
                        onValueChange = { value ->
                            if (value.length <= 8 && value.all { it.isDigit() }) {
                                onMeterValueChange(value)
                            }
                        },
                        enabled = inputEnabled,
                        label = { Text("검침 값 (Ton 단위: 5자리 + 소수점 3자리)") },
                        placeholder = { Text("12345678") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                CommandType.REPORT_CYCLE -> {
                    Text(
                        text = "전송 주기 입력 (1byte)",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = singleValue,
                        onValueChange = { value ->
                            val next = value.uppercase()
                            if (next.length <= 2 && next.all { it.isDigit() || it in 'A'..'F' }) {
                                onSingleValueChange(next)
                            }
                        },
                        enabled = inputEnabled,
                        label = { Text("전송 주기 설정값 (예: 06 = 6시간 주기보고)") },
                        placeholder = { Text("06") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    )
                }
                CommandType.CALIBRATION -> {
                    val negativeTooLarge = !calibrationPositive &&
                        A113Command.rawOf(calibrationValue) > A113Command.maxNegativeRaw(meterValue)
                    Text(
                        text = "보정 방향",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (calibrationPositive) {
                            Button(
                                onClick = { onCalibrationPositiveChange(true) },
                                modifier = Modifier.weight(1f),
                                enabled = inputEnabled,
                            ) { Text("양수 보정") }
                        } else {
                            OutlinedButton(
                                onClick = { onCalibrationPositiveChange(true) },
                                modifier = Modifier.weight(1f),
                                enabled = inputEnabled,
                            ) { Text("양수 보정") }
                        }
                        if (!calibrationPositive) {
                            Button(
                                onClick = { onCalibrationPositiveChange(false) },
                                modifier = Modifier.weight(1f),
                                enabled = inputEnabled,
                            ) { Text("음수 보정") }
                        } else {
                            OutlinedButton(
                                onClick = { onCalibrationPositiveChange(false) },
                                modifier = Modifier.weight(1f),
                                enabled = inputEnabled,
                            ) { Text("음수 보정") }
                        }
                    }
                    Text(
                        text = if (isAdmin) {
                            "한 방향만 전송하고 다른 값은 0입니다. 1을 입력하면 0.1 ton이며 전송값은 0001입니다. 음수는 -를 붙여도 됩니다. 음수로 내리면 검침값은 0까지만 줄어들고, 한 번에 최대 6553.5 ton입니다."
                        } else {
                            "1을 입력하면 0.1 ton입니다. 음수는 -를 붙여도 됩니다. 음수로 내리면 검침값은 0까지만 줄어듭니다."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = calibrationValue,
                        onValueChange = { value ->
                            if (value.contains('-')) onCalibrationPositiveChange(false)
                            val digits = value.filter { it.isDigit() }
                            if (digits.length > 5) return@OutlinedTextField
                            val normalized = digits.toIntOrNull()?.takeIf { it <= 0xFFFF }?.toString().orEmpty()
                            if (digits.isEmpty() || normalized.isNotEmpty()) {
                                onCalibrationChange(if (digits.isEmpty()) "" else normalized)
                            }
                        },
                        enabled = inputEnabled,
                        label = { Text(if (calibrationPositive) "양수 보정 (ton)" else "음수 보정 (ton)") },
                        placeholder = { Text("0.0") },
                        singleLine = true,
                        visualTransformation = tenthTonTransformation(negative = !calibrationPositive),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    if (negativeTooLarge) {
                        Text(
                            text = "이 값만큼 내리면 검침값이 0 아래로 내려갑니다.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                CommandType.NFC_READ -> {
                    Text(
                        text = "태그에 저장된 값을 HEX로 읽어 필드별로 분류합니다.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CommandType.NFC_START,
                CommandType.REBUILD_ALL,
                CommandType.DEV_RESET,
                CommandType.NFC_EXIT -> { /* 입력 필드 없음 */ }
            }

            // 미리보기 카드
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                val isReadResult = isReadCommand &&
                    writeState is NfcWriteState.Success && writeState.isRead
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = if (isReadResult) {
                        Alignment.Start
                    } else {
                        Alignment.CenterHorizontally
                    },
                ) {
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = if (isReadCommand) "읽기 결과" else "미리보기",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (isReadResult) TextAlign.Start else TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (isReadResult) {
                        ReadResultList(text = displayValue, showRawPayload = isAdmin)
                    } else {
                        Text(
                            text = displayValue,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (isReadCommand || isAdmin) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                !isReadCommand -> "전송 명령: $command"
                                writeState is NfcWriteState.Success && writeState.isRead -> "길게 눌러 원하는 구간을 선택해 복사할 수 있습니다"
                                writeState is NfcWriteState.AwaitingTag -> "태그에 폰을 대주세요"
                                else -> "NFC Read 후 태그를 대면 여기에 표시됩니다"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            WriteStatusCard(
                writeState = writeState,
                isReadCommand = isReadCommand,
                isReadSession = isReadSession,
                isNfcSessionActive = isNfcSessionActive,
                isAdmin = isAdmin,
            )
        }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = canWrite,
                onClick = { onWriteClick(selectedType, command) },
            ) {
                Text(
                    text = when {
                        writeState is NfcWriteState.AwaitingTag -> "태그 대기 중..."
                        writeState is NfcWriteState.Writing && isReadSession -> "읽는 중..."
                        writeState is NfcWriteState.Writing -> "전송 중..."
                        isReadCommand -> "NFC Read"
                        else -> "NFC Write"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (writeState is NfcWriteState.AwaitingTag) {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onCancelWrite,
                ) {
                    Text("태그 대기 취소")
                }
            }
            }
        }
    }

    if (showConfirmDialog && isValid) {
        AlertDialog(
            onDismissRequest = onDismissConfirm,
            title = { Text(selectedType.visibleTitle(isAdmin)) },
            text = {
                Text(
                    if (isReadCommand) {
                        "태그에 저장된 내용을 읽어오시겠습니까?"
                    } else if (isAdmin) {
                        "다음 명령을 전송하시겠습니까?\n\n전송 명령: $command"
                    } else {
                        "이 설정을 단말기에 전송하시겠습니까?"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { onConfirmWrite(selectedType, command) }) {
                    Text(if (isReadCommand) "NFC Read" else "NFC Write")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissConfirm) { Text("취소") }
            },
        )
    }
}

@Composable
private fun ReadResultList(text: String, showRawPayload: Boolean) {
    SelectionContainer(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.fillMaxWidth()) {
        text.split("\n\n").forEach { block ->
            val lines = block.lines().filter { it.isNotBlank() }
            if (lines.size >= 2 && lines.first() == "원본") {
                if (!showRawPayload) return@forEach
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = lines.first(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    text = lines.drop(1).joinToString(""),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else if (lines.size >= 2) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = lines.first(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = lines.drop(1).joinToString("\n"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            } else if (lines.isNotEmpty()) {
                Text(
                    text = lines.first(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
    }
}

@Composable
private fun StatusCard(message: String, containerColor: Color, contentColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Text(
            modifier = Modifier.padding(16.dp),
            text = message,
            color = contentColor,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun WriteStatusCard(
    writeState: NfcWriteState,
    isReadCommand: Boolean,
    isReadSession: Boolean,
    isNfcSessionActive: Boolean,
    isAdmin: Boolean,
) {
    val (message, containerColor, contentColor) = when (writeState) {
        NfcWriteState.Idle -> Triple(
            when {
                isReadCommand -> "NFC Read를 누른 뒤 태그에 폰을 대주세요."
                !isNfcSessionActive -> if (isAdmin) {
                    "먼저 NFC 모드 진입(A101)을 Write 하면 나머지 메뉴가 표시됩니다."
                } else {
                    "먼저 NFC 모드 진입을 Write 하면 나머지 메뉴가 표시됩니다."
                }
                else -> "메뉴 선택 후 NFC Write를 눌러주세요."
            },
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        NfcWriteState.AwaitingTag -> Triple(
            "단말기에 모바일을 인접해주세요. 15초 동안 대기합니다.",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        NfcWriteState.Writing -> Triple(
            if (isReadSession) "태그를 읽는 중입니다..." else "명령을 전송하는 중입니다...",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        is NfcWriteState.Success -> Triple(
            if (writeState.isRead) {
                "읽기 완료. 결과는 위 카드에서 확인하세요."
            } else {
                val baseMessage = "설정 완료: ${writeState.displayValue}"
                if (writeState.commandPrefix == A101Command.PREFIX) {
                    "$baseMessage\n단말기 파란색 LED가 1초 간격으로 깜빡이면 NFC 모드에 들어온 것입니다."
                } else {
                    baseMessage
                }
            },
            Color(0xFFDFF6DD),
            Color(0xFF1E4620),
        )
        is NfcWriteState.Error -> Triple(
            writeState.message,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Text(
            modifier = Modifier.padding(16.dp),
            text = message,
            color = contentColor,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun tenthTonTransformation(negative: Boolean): VisualTransformation {
    return VisualTransformation { text ->
        val shown = A113Command.formatInput(text.text, negative && text.text.isNotEmpty())
        TransformedText(
            AnnotatedString(shown),
            TenthTonOffsetMapping(text.text.length, shown.startsWith("-")),
        )
    }
}

private class TenthTonOffsetMapping(
    private val length: Int,
    private val hasSign: Boolean,
) : OffsetMapping {
    private val sign = if (hasSign) 1 else 0

    override fun originalToTransformed(offset: Int): Int {
        if (length == 0) return 0
        val coerced = offset.coerceIn(0, length)
        return if (length == 1) {
            sign + 2 + coerced
        } else {
            sign + if (coerced == length) coerced + 1 else coerced
        }
    }

    override fun transformedToOriginal(offset: Int): Int {
        if (length == 0) return 0
        return if (length == 1) {
            (offset - sign - 2).coerceIn(0, length)
        } else {
            val shifted = (offset - sign).coerceAtLeast(0)
            val original = if (shifted <= length - 1) shifted else shifted - 1
            original.coerceIn(0, length)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MeterSettingScreenPreview() {
    MyApplicationTheme {
        MeterSettingScreen(
            integerPart = "12",
            decimalPart = "345678",
            singleValue = "06",
            meterValue = "12345678",
            calibrationValue = "0",
            calibrationPositive = true,
            writeState = NfcWriteState.Idle,
            nfcAvailable = true,
            nfcEnabled = true,
            showConfirmDialog = false,
            isNfcSessionActive = false,
            onIntegerChange = {},
            onDecimalChange = {},
            onSingleValueChange = {},
            onMeterValueChange = {},
            onCalibrationChange = {},
            onCalibrationPositiveChange = {},
            onWriteClick = { _, _ -> },
            onConfirmWrite = { _, _ -> },
            onDismissConfirm = {}
        )
    }
}