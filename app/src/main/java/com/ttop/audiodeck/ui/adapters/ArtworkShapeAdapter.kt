package com.ttop.audiodeck.ui.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewpager.widget.PagerAdapter
import com.ttop.audiodeck.core.model.theme.ArtworkShapeTheme
import com.ttop.audiodeck.databinding.ItemPagerBinding
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet

class ArtworkShapeAdapter(private val context: Context) : PagerAdapter() {

    override fun instantiateItem(collection: ViewGroup, position: Int): Any {
        val artworkShapeThemes = ArtworkShapeTheme.entries[position]
        val inflater = LayoutInflater.from(collection.context)

        val binding = ItemPagerBinding.inflate(inflater)
        collection.addView(binding.root)

        binding.image.setImageResource(artworkShapeThemes.drawableResId)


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
        return ArtworkShapeTheme.entries.size
    }

    override fun isViewFromObject(view: View, `object`: Any): Boolean {
        return view === `object`
    }

    override fun getPageTitle(position: Int): CharSequence {
        return context.getString(ArtworkShapeTheme.entries[position].titleRes)
    }
}