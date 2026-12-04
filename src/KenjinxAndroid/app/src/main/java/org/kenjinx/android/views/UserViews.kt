package org.kenjinx.android.views

import org.kenjinx.android.R

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.MainViewModel
import androidx.compose.ui.res.stringResource

class UserViews {
    companion object {
        @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
        @Composable
        fun Main(viewModel: MainViewModel) {
            val reload = remember { mutableStateOf(true) }
            val backGuard = SavesViews.rememberBackGuard()

            fun refresh() {
                viewModel.userViewModel.refreshUsers()
                reload.value = true
            }
            LaunchedEffect(reload.value) {
                reload.value = false
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(title = {
                        Text(text = stringResource(R.string.users_title))
                    },
                        navigationIcon = {
                            IconButton(onClick = { backGuard.navigate { viewModel.navController?.popBackStack() } }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                            }
                        })
                }) { contentPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(RoundedCornerShape(20.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = stringResource(R.string.selected_user))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                            if (viewModel.userViewModel.openedUser.id.isNotEmpty()) {
                                val openUser = viewModel.userViewModel.openedUser
                                val userBitmap = openUser.userPicture?.let {
                                    BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap()
                                }
                                if (userBitmap != null) {
                                    Image(
                                        bitmap = userBitmap,
                                        contentDescription = stringResource(R.string.selected_user_image),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(48.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = openUser.username)
                                    Text(text = openUser.id)
                                }
                            }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(RoundedCornerShape(20.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = stringResource(R.string.available_users))
                            IconButton(onClick = {
                                refresh()
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh_users)
                                )
                            }
                        }
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(1),
                            modifier = Modifier
                                .height(104.dp)
                                .fillMaxSize()
                        ) {
                            if (viewModel.userViewModel.userList.isNotEmpty()) {
                                items(viewModel.userViewModel.userList) { user ->
                                    val userBitmap = user.userPicture?.let {
                                        BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap()
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.combinedClickable(
                                            onClick = {
                                                viewModel.userViewModel.openUser(user)
                                                reload.value = true
                                            })
                                    ){
                                        if (userBitmap != null) {
                                            Image(
                                                bitmap = userBitmap,
                                                contentDescription = stringResource(R.string.selected_user_image),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .clip(CircleShape)
                                                    .size(96.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Outlined.Person,
                                                contentDescription = stringResource(R.string.selected_user_image),
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .clip(CircleShape)
                                                    .size(96.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}
