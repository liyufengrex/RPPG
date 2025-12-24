package com.ai.common.tool

import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commit
import androidx.lifecycle.LifecycleOwner
import com.ai.common.ext.launchWhenResumed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


fun LifecycleOwner.requestPermission(
    p1: String,
    block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit
) {
    requestPermission(block, arrayOf(p1))
}

fun LifecycleOwner.requestPermission(
    p1: String,
    p2: String,
    block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit
) {
    requestPermission(block, arrayOf(p1, p2))
}


fun LifecycleOwner.requestPermission(
    p1: String,
    p2: String,
    p3: String,
    block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit
) {
    requestPermission(block, arrayOf(p1, p2, p3))
}

fun LifecycleOwner.requestPermission(
    p1: String,
    p2: String,
    p3: String,
    p4: String,
    block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit
) {
    requestPermission(block, arrayOf(p1, p2, p3, p4))
}

fun LifecycleOwner.requestPermission(
    block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit,
    permissions: Array<String>
) {
    // 首先检查是否已经拥有所有权限
    val context = when (this) {
        is FragmentActivity -> this
        is Fragment -> requireContext()
        else -> throw RuntimeException("requestPermission LifecycleOwner必须是activity或fragment")
    }

    // 过滤出未授权的权限
    val needRequestPermissions = permissions.filter { permission ->
        ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
    }.toTypedArray()

    // 如果所有权限都已授予，直接返回成功
    if (needRequestPermissions.isEmpty()) {
        block(true, arrayOf(), arrayOf())
        return
    }

    runCatching {
        when (this@requestPermission) {
            is FragmentActivity -> {
                PermissionFragment.getPermissionFragment(this@requestPermission, block)
                    .requestPermission(needRequestPermissions)
            }

            is Fragment -> {
                PermissionFragment.getPermissionFragment(
                    this@requestPermission.requireActivity(), block
                ).requestPermission(needRequestPermissions)
            }

            else -> {
                throw RuntimeException("requestPermission LifecycleOwner必须是activity或fragment")
            }
        }
    }.onFailure {
        block(false, needRequestPermissions, arrayOf())
    }
}


/**
 * 权限申请代理fragment
 * 由于launcher不能在activity使用时随时创建，因此需要代理fragment，以便于回调能随时接收、修改
 */
class PermissionFragment : Fragment() {
    companion object {
        private const val TAG = "PermissionFragment"
        fun getPermissionFragment(
            activity: FragmentActivity,
            block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit
        ): PermissionFragment {
            var permissionFragment = findPermissionsFragment(activity)
            if (permissionFragment == null) {
                permissionFragment = PermissionFragment()
                activity.supportFragmentManager.commit(true) {
                    add(permissionFragment, TAG)
                }
            }
            permissionFragment.block = block
            return permissionFragment
        }

        private fun findPermissionsFragment(activity: FragmentActivity): PermissionFragment? {
            return activity.supportFragmentManager.findFragmentByTag(TAG) as? PermissionFragment
        }
    }

    private var block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit =
        { _, _, _ -> }

    private val launcher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        launchWhenResumed {
            dealResult(requireActivity(), result, block)
            requireActivity().supportFragmentManager.commit(true) {
                remove(this@PermissionFragment)
            }
        }
    }

    fun requestPermission(
        permissions: Array<String>
    ) {
        launchWhenResumed {
            launcher.launch(permissions)
        }
    }

    /**
     * 处理请求权限结果
     */
    private suspend fun dealResult(
        activity: FragmentActivity,
        result: Map<String, Boolean>,
        block: (granted: Boolean, deniedList: Array<String>, alwaysDeniedList: Array<String>) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val allDeniedList = result.filterValues { !it }.mapNotNull { it.key }
        val alwaysDeniedList = allDeniedList.filter {
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity, it
            )
        }
        val deniedList = allDeniedList - alwaysDeniedList.toSet()
        var granted = true
        if (allDeniedList.isNotEmpty()) {
            granted = false
        }
        withContext(Dispatchers.Main) {
            block(granted, deniedList.toTypedArray(), alwaysDeniedList.toTypedArray())
        }
    }

}

/**
 * 检查权限是否已授权
 * @param permissions 要检查的权限数组
 * @return Pair<Boolean, Array<String>>
 *         first: 是否所有权限都已授权
 *         second: 未授权的权限列表
 */
fun LifecycleOwner.checkPermissionsGranted(vararg permissions: String): Pair<Boolean, Array<String>> {
    val context = when (this) {
        is FragmentActivity -> this
        is Fragment -> requireContext()
        else -> throw RuntimeException("checkPermissionsGranted LifecycleOwner必须是activity或fragment")
    }

    // 过滤出未授权的权限
    val deniedPermissions = permissions.filter { permission ->
        ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
    }.toTypedArray()

    // 返回是否全部授权和未授权的权限列表
    return Pair(deniedPermissions.isEmpty(), deniedPermissions)
}

/**
 * 检查单个权限是否已授权
 * @param permission 要检查的权限
 * @return Boolean 是否已授权
 */
fun LifecycleOwner.isPermissionGranted(permission: String): Boolean {
    val context = when (this) {
        is FragmentActivity -> this
        is Fragment -> requireContext()
        else -> throw RuntimeException("isPermissionGranted LifecycleOwner必须是activity或fragment")
    }

    return ContextCompat.checkSelfPermission(
        context, permission
    ) == PackageManager.PERMISSION_GRANTED
}

/**
 * 检查多个权限是否全部已授权
 * @param permissions 要检查的权限
 * @return Boolean 是否全部已授权
 */
fun LifecycleOwner.isPermissionsGranted(vararg permissions: String): Boolean {
    val context = when (this) {
        is FragmentActivity -> this
        is Fragment -> requireContext()
        else -> throw RuntimeException("isPermissionGranted LifecycleOwner必须是activity或fragment")
    }
    return permissions.all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}


