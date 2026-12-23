package eu.flashsoft.automatic_data_disconnect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
    var currentRouteId by remember { mutableIntStateOf(R.id.navigation_home) }

    Scaffold(
        modifier = modifier.fillMaxSize().systemBarsPadding(),
        bottomBar = {
            BottomNavigation {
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
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            AndroidView(
                factory = { context ->
                    FragmentContainerView(context).apply {
                        id = R.id.nav_host_container
                        doOnAttach { v ->
                            val activity = v.context as? FragmentActivity
                            if (activity != null && activity.supportFragmentManager.findFragmentById(id) == null) {
                                val navHostFragment = NavHostFragment.create(R.navigation.mobile_navigation)
                                activity.supportFragmentManager.beginTransaction()
                                    .add(id, navHostFragment)
                                    .setPrimaryNavigationFragment(navHostFragment)
                                    .commit()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
