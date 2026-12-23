package eu.flashsoft.automatic_data_disconnect

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.primarySurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnAttach
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment

@Composable
fun MainScreen(
    navControllerProvider: () -> NavController?,
    modifier: Modifier = Modifier
) {
    var currentRouteId by rememberSaveable { mutableIntStateOf(R.id.navigation_home) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Surface(
                color = MaterialTheme.colors.primarySurface,
                elevation = 4.dp
            ) {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    elevation = 0.dp,
                    title = {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = stringResource(id = R.string.app_name))
                    }
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colors.primarySurface,
                elevation = 8.dp
            ) {
                BottomNavigation(
                    modifier = Modifier.navigationBarsPadding(),
                    elevation = 0.dp
                ) {
                    BottomNavigationItem(
                        icon = { Icon(painter = painterResource(id = R.drawable.ic_baseline_settings_24), contentDescription = null) },
                        label = { Text(stringResource(id = R.string.title_home)) },
                        selected = currentRouteId == R.id.navigation_home,
                        onClick = {
                            currentRouteId = R.id.navigation_home
                            navControllerProvider()?.navigate(R.id.navigation_home)
                        }
                    )
                    BottomNavigationItem(
                        icon = { Icon(painter = painterResource(id = R.drawable.ic_baseline_archive_24), contentDescription = null) },
                        label = { Text(stringResource(id = R.string.title_dashboard)) },
                        selected = currentRouteId == R.id.navigation_dashboard,
                        onClick = {
                            currentRouteId = R.id.navigation_dashboard
                            navControllerProvider()?.navigate(R.id.navigation_dashboard)
                        }
                    )
                    BottomNavigationItem(
                        icon = { Icon(painter = painterResource(id = R.drawable.ic_baseline_help_24), contentDescription = null) },
                        label = { Text(stringResource(id = R.string.title_notifications)) },
                        selected = currentRouteId == R.id.navigation_notifications,
                        onClick = {
                            currentRouteId = R.id.navigation_notifications
                            navControllerProvider()?.navigate(R.id.navigation_notifications)
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            AndroidView(
                factory = { context ->
                    FragmentContainerView(context).apply {
                        id = R.id.nav_host_container
                        doOnAttach { container ->
                            val activity = container.context as? FragmentActivity ?: return@doOnAttach
                            val fm = activity.supportFragmentManager
                            val existing = fm.findFragmentById(container.id)
                            val tx = fm.beginTransaction()
                            if (existing != null) {
                                tx.remove(existing)
                            }
                            val navHostFragment = NavHostFragment.create(R.navigation.mobile_navigation)
                            tx.add(container.id, navHostFragment)
                                .setPrimaryNavigationFragment(navHostFragment)
                                .commitNowAllowingStateLoss()

                            if (currentRouteId != R.id.navigation_home) {
                                navHostFragment.navController.navigate(currentRouteId)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
