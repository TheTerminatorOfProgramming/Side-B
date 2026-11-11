/*
 * Copyright (C) 2011 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.ttop.audiodeck.ui.adapters.pager

import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Lifecycle
import androidx.viewpager.widget.PagerAdapter

/**
 * Implementation of [PagerAdapter] that
 * uses a [Fragment] to manage each page. This class also handles
 * saving and restoring of fragment's state.
 * 
 * 
 * 
 * This version of the pager is more useful when there are a large number
 * of pages, working more like a list view.  When pages are not visible to
 * the user, their entire fragment may be destroyed, only keeping the saved
 * state of that fragment.  This allows the pager to hold on to much less
 * memory associated with each visited page as compared to
 * [androidx.fragment.app.FragmentPagerAdapter] at the cost of potentially more overhead when
 * switching between pages.
 * 
 * 
 * 
 * When using FragmentPagerAdapter the host ViewPager must have a
 * valid ID set.
 * 
 * 
 * 
 * Subclasses only need to implement [.getItem]
 * and [.getCount] to have a working adapter.
 * 
 * 
 * 
 * Here is an example implementation of a pager containing fragments of
 * lists:
 * 
 * 
 * {@sample development/samples/Support13Demos/src/com/example/android/supportv13/app/FragmentStatePagerSupport.java
 * * complete}
 * 
 * 
 * 
 * The `R.layout.fragment_pager` resource of the top-level fragment is:
 * 
 * 
 * {@sample development/samples/Support13Demos/res/layout/fragment_pager.xml
 * * complete}
 * 
 * 
 * 
 * The `R.layout.fragment_pager_list` resource containing each
 * individual fragment's layout is:
 * 
 * 
 * {@sample development/samples/Support13Demos/res/layout/fragment_pager_list.xml
 * * complete}
 */
abstract class CustomFragmentStatePagerAdapter(private val mFragmentManager: FragmentManager) :
    PagerAdapter() {
    private var mCurTransaction: FragmentTransaction? = null

    private val mSavedState = ArrayList<Fragment.SavedState?>()
    private val mFragments = ArrayList<Fragment?>()
    private var mCurrentPrimaryItem: Fragment? = null

    /**
     * Return the Fragment associated with a specified position.
     */
    abstract fun getItem(position: Int): Fragment

    override fun startUpdate(container: ViewGroup) {
    }

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        if (mFragments.size > position) {
            val f = mFragments[position]
            if (f != null) {
                return f
            }
        }

        if (mCurTransaction == null) {
            mCurTransaction = mFragmentManager.beginTransaction()
        }

        val fragment = getItem(position)
        Log.v(TAG, "Adding item #$position: f=$fragment")
        if (mSavedState.size > position) {
            val fss = mSavedState[position]
            if (fss != null) {
                fragment.setInitialSavedState(fss)
            }
        }
        while (mFragments.size <= position) {
            mFragments.add(null)
        }
        fragment.setMenuVisibility(false)

        mFragments[position] = fragment
        mCurTransaction!!.add(container.id, fragment)
        mCurTransaction!!.setMaxLifecycle(fragment, Lifecycle.State.STARTED)

        return fragment
    }

    override fun destroyItem(container: ViewGroup, position: Int, `object`: Any) {
        val fragment = `object` as Fragment

        if (mCurTransaction == null) {
            mCurTransaction = mFragmentManager.beginTransaction()
        }
        Log.v(TAG, "Removing item #" + position + ": f=" + `object` + " v=" + `object`.view)
        while (mSavedState.size <= position) {
            mSavedState.add(null)
        }
        mSavedState[position] = if (fragment.isAdded)
            mFragmentManager.saveFragmentInstanceState(fragment)
        else
            null
        mFragments[position] = null

        mCurTransaction!!.remove(fragment)
        if (fragment === mCurrentPrimaryItem) {
            mCurrentPrimaryItem = null
        }
    }

    override fun setPrimaryItem(container: ViewGroup, position: Int, `object`: Any) {
        val fragment = `object` as Fragment
        if (fragment !== mCurrentPrimaryItem) {
            if (mCurTransaction == null) {
                mCurTransaction = mFragmentManager.beginTransaction()
            }
            if (mCurrentPrimaryItem != null) {
                mCurrentPrimaryItem!!.setMenuVisibility(false)
                mCurTransaction!!.setMaxLifecycle(mCurrentPrimaryItem!!, Lifecycle.State.STARTED)
            }
            fragment.setMenuVisibility(true)
            mCurTransaction!!.setMaxLifecycle(fragment, Lifecycle.State.RESUMED)

            mCurrentPrimaryItem = fragment
        }
    }

    override fun finishUpdate(container: ViewGroup) {
        if (mCurTransaction != null) {
            mCurTransaction!!.commitAllowingStateLoss()
            mCurTransaction = null
        }
    }

    override fun isViewFromObject(view: View, `object`: Any): Boolean {
        return (`object` as Fragment).view === view
    }

    override fun saveState(): Parcelable? {
        var state: Bundle? = null
        if (mSavedState.isNotEmpty()) {
            state = Bundle()
            val fss = arrayOfNulls<Fragment.SavedState>(mSavedState.size)
            mSavedState.toArray<Fragment.SavedState?>(fss)
            state.putParcelableArray("states", fss)
        }
        for (i in mFragments.indices) {
            val f = mFragments[i]
            if (f != null && f.isAdded) {
                if (state == null) {
                    state = Bundle()
                }
                val key = "f$i"
                mFragmentManager.putFragment(state, key, f)
            }
        }
        return state
    }

    override fun restoreState(state: Parcelable?, loader: ClassLoader?) {
        if (state != null) {
            val bundle = state as Bundle
            bundle.setClassLoader(loader)
            val fss = bundle.getParcelableArray("states", Fragment.SavedState::class.java)
            mSavedState.clear()
            mFragments.clear()
            if (fss != null) {
                for (parcelable in fss) {
                    mSavedState.add(parcelable)
                }
            }
            val keys: Iterable<String> = bundle.keySet()
            for (key in keys) {
                if (key.startsWith("f")) {
                    val index = key.substring(1).toInt()
                    try {
                        val f = mFragmentManager.getFragment(bundle, key)
                        if (f != null) {
                            while (mFragments.size <= index) {
                                mFragments.add(null)
                            }
                            f.setMenuVisibility(false)
                            mFragments[index] = f
                        } else {
                            Log.w(TAG, "Bad fragment at key $key")
                        }
                    } catch (e: IllegalStateException) {
                        //TODO: Fix 'Fragment is no longer active'
                        Log.w(TAG, "FixMe: ", e)
                    }
                }
            }
        }
    }

    protected fun getFragment(position: Int): Fragment? {
        if (position < mFragments.size && position >= 0) {
            return mFragments[position]
        }
        return null
    }

    companion object {
        val TAG: String = CustomFragmentStatePagerAdapter::class.java.getSimpleName()
    }
}
