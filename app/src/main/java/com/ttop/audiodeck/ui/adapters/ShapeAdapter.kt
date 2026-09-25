package com.ttop.audiodeck.ui.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewpager.widget.PagerAdapter
import com.ttop.audiodeck.core.model.theme.ShapeTheme
import com.ttop.audiodeck.databinding.ItemPagerBinding
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet

class ShapeAdapter(private val context: Context) : PagerAdapter() {

    override fun instantiateItem(collection: ViewGroup, position: Int): Any {
        val shapeThemes = ShapeTheme.entries[position]
        val inflater = LayoutInflater.from(collection.context)

        val binding = ItemPagerBinding.inflate(inflater)
        collection.addView(binding.root)

        binding.image.setImageResource(shapeThemes.drawableResId)


        if (!context.resources.isTablet && context.resources.isLandscape) {
            binding.image.visibility = View.GONE
        }else {
            binding.image.visibility = View.VISIBLE
        }

        return binding.root
    }

    override fun destroyItem(collection: ViewGroup, position: Int, view: Any) {
        collection.removeView(view as View)
    }

    override fun getCount(): Int {
        return ShapeTheme.entries.size
    }

    override fun isViewFromObject(view: View, `object`: Any): Boolean {
        return view === `object`
    }

    override fun getPageTitle(position: Int): CharSequence {
        return context.getString(ShapeTheme.entries[position].titleRes)
    }
}