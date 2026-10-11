package com.ttop.audiodeck.ui.adapters.pager

import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Lifecycle
import androidx.viewpager.widget.PagerAdapter
import java.util.ArrayList

abstract class CustomFragmentStatePagerAdapter(private val fragmentManager: FragmentManager) : PagerAdapter() {
    private var curTransaction: FragmentTransaction? = null

    private val savedState = ArrayList<Fragment.SavedState?>()
    private val fragments = ArrayList<Fragment?>()
    private var currentPrimaryItem: Fragment? = null

    abstract fun getItem(position: Int): Fragment

    override fun startUpdate(container: ViewGroup) {}

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        if (fragments.size > position) {
            val f = fragments[position]
            if (f != null) {
                return f
            }
        }

        if (curTransaction == null) {
            curTransaction = fragmentManager.beginTransaction()
        }

        val fragment = getItem(position)
        Log.v(TAG, "Adding item #$position: f=$fragment")
        if (savedState.size > position) {
            val fss = savedState[position]
            if (fss != null) {
                fragment.setInitialSavedState(fss)
            }
        }
        while (fragments.size <= position) {
            fragments.add(null)
        }
        fragment.setMenuVisibility(false)

        fragments[position] = fragment
        curTransaction!!.add(container.id, fragment)
        curTransaction!!.setMaxLifecycle(fragment, Lifecycle.State.STARTED)

        return fragment
    }

    override fun destroyItem(container: ViewGroup, position: Int, objectVal: Any) {
        val fragment = objectVal as Fragment

        if (curTransaction == null) {
            curTransaction = fragmentManager.beginTransaction()
        }
        Log.v(TAG, "Removing item #$position: f=$objectVal v=${fragment.view}")
        while (savedState.size <= position) {
            savedState.add(null)
        }
        savedState[position] = if (fragment.isAdded) {
            fragmentManager.saveFragmentInstanceState(fragment)
        } else {
            null
        }
        fragments[position] = null

        curTransaction!!.remove(fragment)
        if (fragment === currentPrimaryItem) {
            currentPrimaryItem = null
        }
    }

    override fun setPrimaryItem(container: ViewGroup, position: Int, objectVal: Any) {
        val fragment = objectVal as Fragment
        if (fragment !== currentPrimaryItem) {
            if (curTransaction == null) {
                curTransaction = fragmentManager.beginTransaction()
            }
            if (currentPrimaryItem != null) {
                currentPrimaryItem!!.setMenuVisibility(false)
                curTransaction!!.setMaxLifecycle(currentPrimaryItem!!, Lifecycle.State.STARTED)
            }
            fragment.setMenuVisibility(true)
            curTransaction!!.setMaxLifecycle(fragment, Lifecycle.State.RESUMED)

            currentPrimaryItem = fragment
        }
    }

    override fun finishUpdate(container: ViewGroup) {
        if (curTransaction != null) {
            curTransaction!!.commitAllowingStateLoss()
            curTransaction = null
        }
    }

    override fun isViewFromObject(view: View, objectVal: Any): Boolean {
        return (objectVal as Fragment).view === view
    }

    override fun saveState(): Parcelable? {
        var state: Bundle? = null
        if (savedState.size > 0) {
            state = Bundle()
            val fss = arrayOfNulls<Fragment.SavedState>(savedState.size)
            savedState.toArray(fss)
            state.putParcelableArray("states", fss)
        }
        for (i in fragments.indices) {
            val f = fragments[i]
            if (f != null && f.isAdded) {
                if (state == null) {
                    state = Bundle()
                }
                val key = "f$i"
                fragmentManager.putFragment(state, key, f)
            }
        }
        return state
    }

    override fun restoreState(state: Parcelable?, loader: ClassLoader?) {
        if (state != null) {
            val bundle = state as Bundle
            bundle.classLoader = loader
            val fss = bundle.getParcelableArray("states")
            savedState.clear()
            fragments.clear()
            if (fss != null) {
                for (parcelable in fss) {
                    savedState.add(parcelable as Fragment.SavedState?)
                }
            }
            val keys = bundle.keySet()
            for (key in keys) {
                if (key.startsWith("f")) {
                    val index = key.substring(1).toInt()
                    try {
                        val f = fragmentManager.getFragment(bundle, key)
                        if (f != null) {
                            while (fragments.size <= index) {
                                fragments.add(null)
                            }
                            f.setMenuVisibility(false)
                            fragments[index] = f
                        } else {
                            Log.w(TAG, "Bad fragment at key $key")
                        }
                    } catch (e: IllegalStateException) {
                        Log.w(TAG, "FixMe: ", e)
                    }
                }
            }
        }
    }

    protected fun getFragment(position: Int): Fragment? {
        if (position < fragments.size && position >= 0) {
            return fragments[position]
        }
        return null
    }

    companion object {
        val TAG: String = CustomFragmentStatePagerAdapter::class.java.simpleName
    }
}
