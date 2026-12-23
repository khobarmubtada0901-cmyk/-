package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.cloud.AccountStatus
import com.example.data.cloud.BOOTSTRAP_SUPER_ADMIN_EMAIL
import com.example.data.cloud.CloudUserProfile
import com.example.data.cloud.FIREBASE_PROJECT_ID
import com.example.data.cloud.normalizePhone
import com.example.data.model.FundType
import com.example.data.model.Kegiatan
import com.example.data.model.Pengumuman
import com.example.data.model.RoleAccess
import com.example.data.model.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.util.ExportHelper
import com.example.util.Formatters

@Composable
fun KegiatanScreen(vm: MainViewModel) {
    val role by vm.currentRole.collectAsStateWithLifecycle()
    val items by vm.kegiatanList.collectAsStateWithLifecycle()
    val canManage = RoleAccess.canManageKegiatan(role)
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Kegiatan?>(null) }
    val canDelete = RoleAccess.canDeleteData(role)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Agenda & Kegiatan Pesantren", "Jadwal kegiatan pendidikan, dakwah, dan wali santri") }
            items(items, key = { it.id }) { k ->
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(k.namaKegiatan, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            val (bg, fg) = semanticStatusColors(k.status)
                            StatusPill(k.status, bg, fg)
                        }
                        Text("${Formatters.formatDateId(k.tanggal)} • ${k.waktu}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Lokasi: ${k.lokasi} • PJ: ${k.penanggungJawab}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(k.deskripsi, style = MaterialTheme.typography.bodySmall)
                        if (canDelete) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = { deleteTarget = k },
                                    modifier = Modifier.testTag("delete_kegiatan_${k.id}")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hapus", color = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (canManage) {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Tambah Kegiatan") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }

    if (showAdd) {
        var nama by remember { mutableStateOf("") }
        var tgl by remember { mutableStateOf(Formatters.todayIso()) }
        var waktu by remember { mutableStateOf("08:00 - 11:00 WIB") }
        var lokasi by remember { mutableStateOf("Masjid Jami'") }
        var pj by remember { mutableStateOf("") }
        var desk by remember { mutableStateOf("") }
        var peserta by remember { mutableStateOf("Semua Santri") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tambah Kegiatan") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nama, { nama = it }, label = { Text("Nama Kegiatan") })
                    OutlinedTextField(tgl, { tgl = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(waktu, { waktu = it }, label = { Text("Waktu") }, singleLine = true)
                    OutlinedTextField(lokasi, { lokasi = it }, label = { Text("Lokasi") }, singleLine = true)
                    OutlinedTextField(pj, { pj = it }, label = { Text("Penanggung Jawab") }, singleLine = true)
                    OutlinedTextField(peserta, { peserta = it }, label = { Text("Peserta") }, singleLine = true)
                    OutlinedTextField(desk, { desk = it }, label = { Text("Deskripsi") })
                }
            },
            confirmButton = {
                Button(enabled = nama.isNotBlank(), onClick = {
                    vm.addKegiatan(nama, tgl, waktu, lokasi, pj, desk, peserta)
                    showAdd = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }

    deleteTarget?.let { k ->
        ConfirmDeleteDialog(
            title = "Hapus Kegiatan?",
            message = "Agenda kegiatan \"${k.namaKegiatan}\" (${Formatters.formatShortDateId(k.tanggal)}) akan dihapus permanen.",
            confirmTag = "confirm_delete_kegiatan",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                vm.deleteKegiatan(k)
                deleteTarget = null
            }
        )
    }
}

@Composable
fun PengumumanScreen(vm: MainViewModel) {
    val role by vm.currentRole.collectAsStateWithLifecycle()
    val items by vm.pengumumanList.collectAsStateWithLifecycle()
    val canManage = RoleAccess.canManagePengumuman(role)
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Pengumuman?>(null) }
    val canDelete = RoleAccess.canDeleteData(role)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Pengumuman Resmi", "Informasi pesantren untuk pengurus, ustaz, dan wali santri") }
            items(items, key = { it.id }) { p ->
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(p.judul, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(p.targetPenerima, Emerald50, Emerald800)
                        }
                        Text(p.isi, style = MaterialTheme.typography.bodySmall)
                        Text("${Formatters.formatDateId(p.tanggal)} • Oleh ${p.pembuat}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (canDelete) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = { deleteTarget = p },
                                    modifier = Modifier.testTag("delete_pengumuman_${p.id}")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hapus", color = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (canManage) {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Buat Pengumuman") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }

    if (showAdd) {
        var judul by remember { mutableStateOf("") }
        var isi by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("Semua Pengguna") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Terbitkan Pengumuman") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(judul, { judul = it }, label = { Text("Judul Pengumuman") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Semua Pengguna", "Wali Santri", "Ustaz", "Pengurus")) { t ->
                            FilterChip(target == t, { target = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(isi, { isi = it }, label = { Text("Isi Pengumuman") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(enabled = judul.isNotBlank() && isi.isNotBlank(), onClick = {
                    vm.addPengumuman(judul, isi, target)
                    showAdd = false
                }) { Text("Terbitkan") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Batal") } }
        )
    }

    deleteTarget?.let { p ->
        ConfirmDeleteDialog(
            title = "Hapus Pengumuman?",
            message = "Pengumuman \"${p.judul}\" akan dihapus permanen untuk seluruh pengguna.",
            confirmTag = "confirm_delete_pengumuman",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                vm.deletePengumuman(p)
                deleteTarget = null
            }
        )
    }
}

@Composable
fun PenggunaScreen(vm: MainViewModel) {
    val role by vm.currentRole.collectAsStateWithLifecycle()
    val cloudUsers by vm.cloudUsers.collectAsStateWithLifecycle()
    val santriList by vm.santriList.collectAsStateWithLifecycle()
    val cloudAuditLogs by vm.cloudAuditLogs.collectAsStateWithLifecycle()
    val localAuditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val cloudAppMeta by vm.cloudAppMeta.collectAsStateWithLifecycle()
    val isSyncing by vm.isSyncingCloud.collectAsStateWithLifecycle()
    val canManage = RoleAccess.canManageUsers(role)
    val canPromoteAdmin = RoleAccess.canPromoteAdmin(role)

    var tab by remember { mutableStateOf(0) }
    var waliFilter by remember { mutableStateOf("Semua") }
    var rejectTarget by remember { mutableStateOf<CloudUserProfile?>(null) }

    if (!canManage && !RoleAccess.canViewAuditLog(role)) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard("Akses Terbatas", "Manajemen akun & persetujuan hanya tersedia bagi Super Admin dan Admin Terpadu.", Icons.Outlined.Lock)
        }
        return
    }

    val pendingUsers = remember(cloudUsers, canPromoteAdmin) {
        cloudUsers.filter {
            it.status == AccountStatus.PENDING &&
                (canPromoteAdmin || it.roleCode !in setOf(UserRole.ADMIN.code, UserRole.SUPER_ADMIN.code))
        }
    }

    val approvedWaliAccounts = remember(cloudUsers) {
        cloudUsers.filter { it.roleCode == UserRole.WALI_SANTRI.code && it.status == AccountStatus.APPROVED }
    }

    val santriWaliPairs = remember(santriList, approvedWaliAccounts) {
        santriList.map { s ->
            val sNis = s.nis.trim().lowercase()
            val sPhoneNorm = normalizePhone(s.noHpWali)
            val matchedWali = approvedWaliAccounts.filter { w ->
                val nisSet = w.linkedSantriNis.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
                (sNis.isNotBlank() && sNis in nisSet) ||
                    (sPhoneNorm.length >= 6 && w.phoneNormalized == sPhoneNorm)
            }
            s to matchedWali
        }
    }

    val syncedSantriCount = remember(santriWaliPairs) { santriWaliPairs.count { it.second.isNotEmpty() } }
    val unsyncedSantriCount = santriWaliPairs.size - syncedSantriCount
    val matchedWaliUids = remember(santriWaliPairs) {
        santriWaliPairs.flatMap { it.second }.map { it.uid }.toSet()
    }
    val unmatchedWaliAccounts = remember(approvedWaliAccounts, matchedWaliUids) {
        approvedWaliAccounts.filter { it.uid !in matchedWaliUids }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (canManage) {
                item(key = "ai_studio_sync_card") {
                    ElevatedCard(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = Emerald50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = Emerald800)
                                Text("Sinkronisasi Cloud & Google AI Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Emerald900)
                            }
                            Text(
                                "Pengembang: ${cloudAppMeta?.developerEmail ?: BOOTSTRAP_SUPER_ADMIN_EMAIL}\nProject Cloud: ${cloudAppMeta?.projectId ?: FIREBASE_PROJECT_ID}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald900
                            )
                            Text(
                                "Akun Super Admin dan Admin Terpadu tersinkron real-time lintas perangkat untuk mengelola persetujuan Ustaz, Wali Santri, dan data santri.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                enabled = !isSyncing,
                                onClick = { vm.syncSantriLookupsToCloud() },
                                modifier = Modifier.fillMaxWidth().testTag("sync_santri_cloud_btn")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sinkronkan Data Santri ke Cloud (Wali Auto-Sync)")
                                }
                            }
                        }
                    }
                }
            }

            item(key = "tabs_pengguna") {
                PrimaryTabRow(selectedTabIndex = tab) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("Akun (${cloudUsers.size})", maxLines = 1) },
                        modifier = Modifier.testTag("tab_akun_online")
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("Wali Tersinkron", maxLines = 1) },
                        modifier = Modifier.testTag("tab_wali_tersinkron")
                    )
                    Tab(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        text = { Text("Audit Cloud", maxLines = 1) },
                        modifier = Modifier.testTag("tab_audit_cloud")
                    )
                }
            }

            if (tab == 0) {
                if (canManage && pendingUsers.isNotEmpty()) {
                    item(key = "pending_header") {
                        SectionHeader(
                            "Menunggu Konfirmasi (${pendingUsers.size})",
                            if (canPromoteAdmin) "Admin Terpadu, Pimpinan, dan Ustaz wajib disetujui terlebih dahulu"
                            else "Ustaz yang disetujui otomatis masuk Data Ustaz"
                        )
                    }
                    items(pendingUsers, key = { "pnd_${it.uid}" }) { u ->
                        ElevatedCard(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = StatusWarningBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (u.googleName.isNotBlank() && !u.googleName.equals(u.fullName, ignoreCase = true)) {
                                            Text("Akun Google: ${u.googleName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (u.phone.isNotBlank()) Text("HP: ${u.phone}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    StatusPill(UserRole.fromCode(u.roleCode).label, Gold50, Gold700)
                                }
                                if (u.roleCode == UserRole.USTAZ.code) {
                                    Text(
                                        "Setelah disetujui, otomatis ditambahkan ke Data Ustaz untuk pembagian santri binaan/kelas.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald800
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.approveCloudAccount(u) },
                                        modifier = Modifier.weight(1f).testTag("approve_user_${u.uid}")
                                    ) { Text("Setujui") }
                                    OutlinedButton(
                                        onClick = { rejectTarget = u },
                                        modifier = Modifier.weight(1f).testTag("reject_user_${u.uid}")
                                    ) { Text("Tolak", color = StatusDanger) }
                                }
                            }
                        }
                    }
                }

                item(key = "all_users_header") {
                    SectionHeader(
                        "Daftar Semua Akun Terdaftar",
                        "Wali Santri & Alumni aktif otomatis; Ustaz & Pimpinan dikonfirmasi Super Admin / Admin"
                    )
                }

                if (cloudUsers.isEmpty()) {
                    item(key = "empty_cloud_users") {
                        EmptyStateCard(
                            "Belum Ada Akun Online",
                            "Daftar akun akan muncul otomatis saat pengguna masuk melalui Google Sign-In.",
                            Icons.Outlined.ManageAccounts
                        )
                    }
                } else {
                    items(cloudUsers, key = { "cu_${it.uid}" }) { u ->
                        val stColors = when (u.status) {
                            AccountStatus.APPROVED -> StatusSuccessBg to StatusSuccess
                            AccountStatus.PENDING -> StatusWarningBg to StatusWarning
                            else -> StatusDangerBg to StatusDanger
                        }
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(u.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (u.googleName.isNotBlank() && !u.googleName.equals(u.fullName, ignoreCase = true)) {
                                            Text("Akun Google: ${u.googleName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(u.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (u.phone.isNotBlank()) {
                                            Text("No. HP: ${u.phone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(UserRole.fromCode(u.roleCode).label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusPill(u.status, stColors.first, stColors.second)
                                }
                                if (u.roleCode == UserRole.USTAZ.code && u.status == AccountStatus.APPROVED) {
                                    Text("Tersinkron ke Data Ustaz ✓", style = MaterialTheme.typography.labelSmall, color = Emerald800, fontWeight = FontWeight.SemiBold)
                                }
                                if (u.linkedSantriNames.isNotBlank()) {
                                    Text("Anak Tersinkron: ${u.linkedSantriNames}", style = MaterialTheme.typography.labelSmall, color = Emerald800)
                                } else if (u.roleCode == UserRole.WALI_SANTRI.code && u.linkedSantriNis.isNotBlank()) {
                                    Text("NIS Tertaut: ${u.linkedSantriNis} (menunggu sinkron)", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                                }
                                if (u.approvalNote.isNotBlank()) {
                                    Text(u.approvalNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else if (tab == 1) {
                item(key = "wali_sync_header") {
                    SectionHeader(
                        "Wali Santri Tersinkron dengan Anak",
                        "Memantau pasangan akun Wali Santri dengan data anak berdasarkan NIS atau No. HP Wali"
                    )
                }
                item(key = "wali_sync_stats") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElevatedCard(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${santriWaliPairs.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Total Santri", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        ElevatedCard(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = StatusSuccessBg),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$syncedSantriCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = StatusSuccess)
                                Text("Tersinkron", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                            }
                        }
                        ElevatedCard(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = StatusWarningBg),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$unsyncedSantriCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = StatusWarning)
                                Text("Belum Ada Wali", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                            }
                        }
                    }
                }
                item(key = "wali_sync_filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Semua", "Tersinkron", "Belum Ada Wali")) { f ->
                            FilterChip(
                                selected = waliFilter == f,
                                onClick = { waliFilter = f },
                                label = { Text(f) },
                                modifier = Modifier.testTag("filter_wali_$f")
                            )
                        }
                    }
                }
                val filteredPairs = santriWaliPairs.filter { (_, walis) ->
                    when (waliFilter) {
                        "Tersinkron" -> walis.isNotEmpty()
                        "Belum Ada Wali" -> walis.isEmpty()
                        else -> true
                    }
                }
                if (filteredPairs.isEmpty()) {
                    item(key = "empty_wali_pairs") {
                        EmptyStateCard(
                            "Tidak Ada Data",
                            "Belum ada santri yang sesuai filter sinkronisasi wali.",
                            Icons.Outlined.FamilyRestroom
                        )
                    }
                } else {
                    items(filteredPairs, key = { "sw_${it.first.id}" }) { (santri, walis) ->
                        val isSynced = walis.isNotEmpty()
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(santri.namaLengkap, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "NIS: ${santri.nis} • Kelas ${santri.kelas}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (santri.ustazPengampuNama.isNotBlank()) {
                                            Text(
                                                "Ustaz: ${santri.ustazPengampuNama}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    StatusPill(
                                        if (isSynced) "Tersinkron" else "Belum Ada Wali",
                                        if (isSynced) StatusSuccessBg else StatusWarningBg,
                                        if (isSynced) StatusSuccess else StatusWarning
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                if (isSynced) {
                                    walis.forEach { w ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = Emerald50, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("Wali: ${w.fullName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Emerald900)
                                                if (w.googleName.isNotBlank() && !w.googleName.equals(w.fullName, ignoreCase = true)) {
                                                    Text("Google: ${w.googleName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text("${w.email}${if (w.phone.isNotBlank()) " • ${w.phone}" else ""}", style = MaterialTheme.typography.labelSmall, color = Emerald800)
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        "No. HP Wali di data santri: ${santri.noHpWali.ifBlank { "-" }}. Wali dapat mendaftar dan menautkan NIS ${santri.nis}.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (unmatchedWaliAccounts.isNotEmpty()) {
                    item(key = "unmatched_wali_header") {
                        SectionHeader(
                            "Akun Wali Belum Cocok Data Santri (${unmatchedWaliAccounts.size})",
                            "Pastikan NIS atau No. HP Wali sesuai dengan data santri"
                        )
                    }
                    items(unmatchedWaliAccounts, key = { "umw_${it.uid}" }) { w ->
                        OutlinedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(w.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${w.email}${if (w.phone.isNotBlank()) " • ${w.phone}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "NIS yang ditautkan: ${w.linkedSantriNis.ifBlank { "Belum diisi" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusWarning
                                )
                            }
                        }
                    }
                }
            } else {
                if (cloudAuditLogs.isNotEmpty()) {
                    item(key = "hdr_cloud_audit") { SectionHeader("Audit Cloud Online", "Aktivitas registrasi, persetujuan peran & sinkronisasi") }
                    items(cloudAuditLogs, key = { "ca_${it.id}" }) { log ->
                        OutlinedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${log.modul} • ${log.aksi}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(log.detail, style = MaterialTheme.typography.bodySmall)
                                Text("Oleh: ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item(key = "hdr_local_audit") { SectionHeader("Audit Aktivitas Modul", "Riwayat tindakan dalam perangkat") }
                items(localAuditLogs, key = { "la_${it.id}" }) { log ->
                    OutlinedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${log.modul} • ${log.aksi}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(log.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(log.detail, style = MaterialTheme.typography.bodySmall)
                            Text("Oleh: ${log.userName} (${log.userRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        var alasan by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Tolak Pengajuan ${target.fullName}") },
            text = {
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it },
                    label = { Text("Alasan Penolakan") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = alasan.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                    onClick = {
                        vm.rejectCloudAccount(target, alasan)
                        rejectTarget = null
                    }
                ) { Text("Tolak Akun") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Batal") } }
        )
    }
}

@Composable
fun LaporanScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val santriList by vm.santriList.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val zakatReceipts by vm.zakatReceipts.collectAsStateWithLifecycle()
    val shodaqohReceipts by vm.shodaqohReceipts.collectAsStateWithLifecycle()
    val devDonations by vm.devDonations.collectAsStateWithLifecycle()
    val kirimanList by vm.kirimanUangList.collectAsStateWithLifecycle()
    val alumniList by vm.alumniList.collectAsStateWithLifecycle()

    var pendingReportKey by remember { mutableStateOf("keuangan") }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            val rows = when (pendingReportKey) {
                "santri" -> santriList.map { "${it.nis} - ${it.namaLengkap}" to "${it.kelas} • ${it.ustazPengampuNama} • ${it.status}" }
                "kiriman" -> kirimanList.map { "${it.nomorKiriman} (${it.keperluan}) - ${if (it.santriId > 0) it.santriNama else it.waliNama}" to "${Formatters.formatRupiah(it.nominal)} • ${it.jenisKiriman} (${it.status})" }
                "alumni" -> alumniList.map { "${it.namaLengkap} (${it.angkatan})" to "${it.pekerjaan} • ${it.kotaDomisili}" }
                "zakat" -> zakatReceipts.map { "${it.namaMuzaki} (${it.kategoriUtama})" to Formatters.formatRupiah(it.nominal) }
                "shodaqoh" -> shodaqohReceipts.map { "${it.namaDonatur} (${it.kategori})" to Formatters.formatRupiah(it.nominal) }
                "pembangunan" -> devDonations.map { "${it.projectNama} - ${it.namaDonatur}" to Formatters.formatRupiah(it.nominal) }
                else -> transactions.filter { !it.isVoided && it.fundType == FundType.OPERASIONAL.code }
                    .map { "${it.nomorTransaksi} (${it.tipe})" to "${Formatters.formatRupiah(it.nominal)} • ${it.kategori}" }
            }
            val title = "Laporan ${pendingReportKey.replaceFirstChar { it.uppercase() }} MY RIMUT"
            val ok = ExportHelper.writeReportPdf(context, uri, title, Formatters.currentMonthPeriod(), user?.fullName ?: "Pengurus", rows)
            vm.showMessage(if (ok) "Laporan PDF berhasil disimpan." else "Gagal menulis berkas PDF.")
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val (headers, rows) = when (pendingReportKey) {
                "santri" -> listOf("NIS", "Nama", "Kelas", "Kelompok", "Ustaz", "Status") to santriList.map { listOf(it.nis, it.namaLengkap, it.kelas, it.kelompokKajian, it.ustazPengampuNama, it.status) }
                "kiriman" -> listOf("Nomor", "Santri", "Wali", "Jenis", "Nominal", "Status", "Tanggal") to kirimanList.map { listOf(it.nomorKiriman, it.santriNama, it.waliNama, it.jenisKiriman, it.nominal.toString(), it.status, it.tanggal) }
                "alumni" -> listOf("NIS", "Nama", "Angkatan", "Tahun Lulus", "Pekerjaan", "Kota", "HP") to alumniList.map { listOf(it.nis, it.namaLengkap, it.angkatan, it.tahunLulus, it.pekerjaan, it.kotaDomisili, it.noHp) }
                "zakat" -> listOf("No Transaksi", "Muzaki", "Kategori", "Nominal", "Tanggal") to zakatReceipts.map { listOf(it.nomorTransaksi, it.namaMuzaki, it.kategoriUtama, it.nominal.toString(), it.tanggal) }
                else -> listOf("No Transaksi", "Dana", "Tipe", "Kategori", "Nominal", "Tanggal") to transactions.map { listOf(it.nomorTransaksi, it.fundType, it.tipe, it.kategori, it.nominal.toString(), it.tanggal) }
            }
            val ok = ExportHelper.writeCsv(context, uri, headers, rows)
            vm.showMessage(if (ok) "Berkas CSV (siap buka di Excel) berhasil disimpan." else "Gagal menyimpan CSV.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("Laporan Resmi & Ekspor", "Kop Pondok Pesantren Riyadlul Muttaqien + ruang tanda tangan") }
        val reports = listOf(
            Triple("keuangan", "Laporan Kas Operasional", "Buku kas masuk/keluar & saldo operasional"),
            Triple("santri", "Laporan Data Santri", "Daftar lengkap ${santriList.size} santri & kelompok ustaz"),
            Triple("kiriman", "Laporan Kiriman Uang Anak", "${kirimanList.size} transaksi uang jajan & makan"),
            Triple("alumni", "Laporan Direktori Alumni", "${alumniList.size} data alumni lintas angkatan"),
            Triple("zakat", "Laporan Dana Zakat", "Penerimaan zakat maal, fitrah & fidyah"),
            Triple("shodaqoh", "Laporan Dana Shodaqoh", "Donasi shodaqoh terpisah"),
            Triple("pembangunan", "Laporan Dana Pembangunan", "Transparansi donasi program pembangunan")
        )
        items(reports) { (key, title, desc) ->
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            pendingReportKey = key
                            pdfLauncher.launch("myrimut_${key}_${Formatters.todayIso()}.pdf")
                        }) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor PDF")
                        }
                        OutlinedButton(onClick = {
                            pendingReportKey = key
                            csvLauncher.launch("myrimut_${key}_${Formatters.todayIso()}.csv")
                        }) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor CSV")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PengaturanScreen(vm: MainViewModel, onSignOut: () -> Unit = { vm.logout() }) {
    val config by vm.appConfig.collectAsStateWithLifecycle()
    val role by vm.currentRole.collectAsStateWithLifecycle()
    val user by vm.currentUser.collectAsStateWithLifecycle()
    val cloudProfile by vm.cloudProfile.collectAsStateWithLifecycle()
    val isSyncing by vm.isSyncingCloud.collectAsStateWithLifecycle()

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setCustomLogoUri(uri.toString())
    }

    var waliPhoneInput by remember(cloudProfile?.phone) { mutableStateOf(cloudProfile?.phone.orEmpty()) }
    var waliNisInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_settings") {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = CircleShape, modifier = Modifier.size(64.dp), color = PureWhite, shadowElevation = 2.dp) {
                        if (config.customLogoUri.isNotBlank()) {
                            AsyncImage(config.customLogoUri, contentDescription = "Logo Pesantren", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Image(
                                painterResource(R.drawable.ic_myrimut_logo),
                                contentDescription = "Logo MY RIMUT",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("MY RIMUT Online", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Pondok Pesantren Riyadlul Muttaqien", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(cloudProfile?.email ?: user?.email.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (RoleAccess.canManageSantri(role)) {
                            TextButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Ganti Logo Pesantren")
                            }
                        }
                    }
                }
            }
        }

        if (role == UserRole.WALI_SANTRI) {
            item(key = "wali_sync_card") {
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sinkronisasi Data Anak (Wali Santri)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Anak tersinkron: ${cloudProfile?.linkedSantriNames?.ifBlank { "Belum tertaut" } ?: "Belum tertaut"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Emerald800
                        )
                        OutlinedTextField(
                            value = waliPhoneInput,
                            onValueChange = { waliPhoneInput = it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' } },
                            label = { Text("No. HP / WhatsApp Wali") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = waliNisInput,
                            onValueChange = { waliNisInput = it },
                            label = { Text("Tambah NIS Anak (Contoh: RM-2026-001)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = !isSyncing,
                            onClick = { vm.refreshWaliSantriLink(waliPhoneInput, waliNisInput) },
                            modifier = Modifier.fillMaxWidth().testTag("wali_sync_child_btn")
                        ) {
                            Text(if (isSyncing) "Menyinkronkan..." else "Sinkronkan Data Anak")
                        }
                    }
                }
            }
        }

        item(key = "prefs_card") {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Preferensi Aplikasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    AlarmToggleRow("Tema Gelap (Dark Mode)", config.darkMode) { vm.setDarkMode(it) }
                    if (RoleAccess.canManageSantri(role)) {
                        AlarmToggleRow("Izinkan Wali Santri Ajukan Izin", config.waliCanRequestIzin) { vm.setWaliCanRequestIzin(it) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Notifikasi yang Diterima", style = MaterialTheme.typography.labelLarge)
                    AlarmToggleRow("Quotes Islami Harian", config.notifQuotes) { vm.setNotifPref("notif_quotes", it) }
                    AlarmToggleRow("Artikel & Ceramah Baru", config.notifArtikel) { vm.setNotifPref("notif_artikel", it) }
                    AlarmToggleRow("Pengumuman Pesantren", config.notifPengumuman) { vm.setNotifPref("notif_pengumuman", it) }
                    AlarmToggleRow("Pengingat Waktu Sholat", config.notifSholat) { vm.setNotifPref("notif_sholat", it) }
                }
            }
        }
        item(key = "cloud_status_card") {
            Surface(shape = RoundedCornerShape(14.dp), color = Emerald50, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Mode Online Aktif (Firebase Cloud Firestore)", style = MaterialTheme.typography.titleSmall, color = Emerald900, fontWeight = FontWeight.Bold)
                    Text(
                        "Akun: ${user?.fullName ?: "-"} (${role.label}) • Login Google Sign-In aktif. " +
                            "Project Cloud: $FIREBASE_PROJECT_ID. " +
                            "Super Admin (Pengembang) disinkronkan ke $BOOTSTRAP_SUPER_ADMIN_EMAIL. " +
                            "Login SMS OTP No. HP & reset sandi Email/Password memerlukan aktivasi manual di Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkDark
                    )
                }
            }
        }
        item(key = "sign_out_btn") {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun Google")
            }
        }
    }
}
