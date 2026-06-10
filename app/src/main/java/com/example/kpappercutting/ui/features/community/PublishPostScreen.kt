package com.example.kpappercutting.ui.features.community

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.ui.theme.PaperRed
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishPostScreen(
    viewModel: CommunityViewModel,
    initialChallengeTag: String? = null,
    initialImageUris: List<Uri> = emptyList(),
    initialDraftUri: Uri? = null,
    onBack: () -> Unit,
    onPublished: () -> Unit = onBack
) {
    var content by remember { mutableStateOf("") }
    var selectedCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedImageUris by remember(initialImageUris) {
        mutableStateOf(initialImageUris.distinct().take(9))
    }
    var shareDraft by remember(initialDraftUri) { mutableStateOf(false) }
    var showLocation by remember { mutableStateOf(false) }
    var locationName by remember { mutableStateOf("") }
    var isPublishing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val categoryOptions = remember(viewModel.uiState.categoryOptions, initialChallengeTag) {
        (viewModel.uiState.categoryOptions + listOfNotNull(initialChallengeTag?.takeIf { it.isNotBlank() }))
            .distinct()
    }

    LaunchedEffect(initialChallengeTag) {
        val tag = initialChallengeTag?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        selectedCategories = selectedCategories + tag
        viewModel.refreshPostCategories()
    }

    fun updateLocationFromDevice() {
        val resolvedLocation = resolveCurrentLocationName(context)
        if (resolvedLocation.isNullOrBlank()) {
            locationName = UserSession.currentUser?.region?.takeIf { it.isNotBlank() } ?: "当前位置"
            Toast.makeText(context, "暂时无法精确定位，将显示当前位置", Toast.LENGTH_SHORT).show()
        } else {
            locationName = resolvedLocation
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            updateLocationFromDevice()
        } else {
            showLocation = false
            locationName = ""
            Toast.makeText(context, "未授权定位，将不显示位置", Toast.LENGTH_SHORT).show()
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val remaining = 9 - selectedImageUris.size
        if (remaining <= 0) {
            Toast.makeText(context, "最多上传9张图片", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }

        val nextImages = (selectedImageUris + uris.take(remaining)).distinct().take(9)
        if (uris.size > remaining) {
            Toast.makeText(context, "最多上传9张图片", Toast.LENGTH_SHORT).show()
        }
        selectedImageUris = nextImages
    }

    Scaffold(

        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("发布动态", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.Close, null) }
                },
                actions = {
                    Button(
                        onClick = {
                            if (selectedImageUris.isEmpty()) {
                                Toast.makeText(context, "请先添加作品图片", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isPublishing = true
                            viewModel.publishPost(
                                context = context,
                                content = content,
                                categories = selectedCategories.toList(),
                                imageUris = selectedImageUris,
                                draftUri = if (shareDraft) initialDraftUri else null,
                                showLocation = showLocation,
                                locationName = locationName,
                                onSuccess = {
                                    Toast.makeText(context, "发布成功，审核通过后将在动态圈展示！", Toast.LENGTH_SHORT).show()
                                    onPublished()
                                },
                                onError = { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    isPublishing = false
                                }
                            )
                        },
                        enabled = !isPublishing,
                        modifier = Modifier
                            .width(64.dp)
                            .height(30.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "发布",
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = if (initialDraftUri != null) "剪纸图片" else "作品图片",
                color = Color(0xFF5D4037),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            ImagePickerGrid(
                selectedImageUris = selectedImageUris,
                onAddClick = { launcher.launch("image/*") },
                onRemove = { uri -> selectedImageUris = selectedImageUris - uri }
            )

            Spacer(Modifier.height(24.dp))

            // 【修正 2】Material 3 使用 OutlinedTextFieldDefaults.colors
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("分享你的剪纸心得...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.LightGray,
                    unfocusedBorderColor = Color(0xFFEEEEEE),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "作品分类",
                color = Color(0xFF5D4037),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryOptions.forEach { category ->
                    val selected = category in selectedCategories
                    CategoryChip(
                        text = category,
                        selected = selected,
                        onClick = {
                            selectedCategories = if (selected) {
                                selectedCategories - category
                            } else {
                                selectedCategories + category
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (initialDraftUri != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF8F6), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = PaperRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("分享草稿", color = Color(0xFF5D4037), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (shareDraft) "开启后别人可点击动态继续编辑" else "关闭后仅分享剪纸图片",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = shareDraft,
                        onCheckedChange = { checked -> shareDraft = checked }
                    )
                }

                Spacer(Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFF8F6), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = PaperRed,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("显示位置", color = Color(0xFF5D4037), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (showLocation && locationName.isNotBlank()) locationName else "关闭后动态不显示定位",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = showLocation,
                    onCheckedChange = { checked ->
                        showLocation = checked
                        if (checked) {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasFine || hasCoarse) {
                                updateLocationFromDevice()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        } else {
                            locationName = ""
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImagePickerGrid(
    selectedImageUris: List<Uri>,
    onAddClick: () -> Unit,
    onRemove: (Uri) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        selectedImageUris.forEach { uri ->
            Box(modifier = Modifier.size(96.dp)) {
                AppAsyncImage(
                    model = uri,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE8E0DA), RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                IconButton(
                    onClick = { onRemove(uri) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(0.45f), CircleShape)
                        .size(24.dp)
                ) {
                    Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (selectedImageUris.size < 9) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFE8E0DA), RoundedCornerShape(10.dp))
                    .clickable { onAddClick() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("${selectedImageUris.size}/9", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) PaperRed else Color(0xFFFFF1EE),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) PaperRed else Color(0xFFFFD2CB)
        )
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else PaperRed,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 12.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun resolveCurrentLocationName(context: Context): String? {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)

    val location: Location = providers.firstNotNullOfOrNull { provider ->
        runCatching {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            ) {
                locationManager.getLastKnownLocation(provider)
            } else {
                null
            }
        }.getOrNull()
    } ?: return null

    return runCatching {
        val address = Geocoder(context, Locale.getDefault())
            .getFromLocation(location.latitude, location.longitude, 1)
            ?.firstOrNull()

        address?.locality
            ?: address?.subAdminArea
            ?: address?.adminArea
    }.getOrNull()
}
