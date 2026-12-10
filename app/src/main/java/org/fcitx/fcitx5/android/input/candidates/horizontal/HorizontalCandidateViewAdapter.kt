/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2024 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates.horizontal

import android.view.ViewGroup
import androidx.annotation.CallSuper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayoutManager
import org.fcitx.fcitx5.android.core.CandidateWord
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.candidates.CandidateItemUi
import org.fcitx.fcitx5.android.input.candidates.CandidateViewHolder
import splitties.dimensions.dp
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.wrapContent
import splitties.views.setPaddingDp

open class HorizontalCandidateViewAdapter(val theme: Theme) :
    RecyclerView.Adapter<CandidateViewHolder>() {

    init {
        setHasStableIds(true)
    }

    var candidates: Array<CandidateWord> = arrayOf()
        private set

    var total = -1
        private set

    /** Candidate indices are slots in the current native result, not word IDs.
     * Keep unchanged slots bound; avoid full RecyclerView invalidation on each key.
     */
    fun updateCandidates(data: Array<CandidateWord>, total: Int, forceRebind: Boolean = false) {
        val previous = candidates
        this.candidates = data
        this.total = total
        val common = minOf(previous.size, data.size)
        var start = -1
        for (i in 0 until common) {
            val changed = forceRebind || previous[i] != data[i]
            if (changed && start < 0) start = i
            if (!changed && start >= 0) {
                notifyItemRangeChanged(start, i - start)
                start = -1
            }
        }
        if (start >= 0) notifyItemRangeChanged(start, common - start)
        if (data.size > common) notifyItemRangeInserted(common, data.size - common)
        if (previous.size > common) notifyItemRangeRemoved(common, previous.size - common)
    }

    override fun getItemCount() = candidates.size

    override fun getItemId(position: Int) = position.toLong()

    @CallSuper
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CandidateViewHolder {
        val ui = CandidateItemUi(parent.context, theme)
        ui.root.apply {
            minimumWidth = dp(40)
            setPaddingDp(10, 0, 10, 0)
            layoutParams = FlexboxLayoutManager.LayoutParams(wrapContent, matchParent)
        }
        return CandidateViewHolder(ui)
    }

    @CallSuper
    override fun onBindViewHolder(holder: CandidateViewHolder, position: Int) {
        holder.update(position, candidates[position])
    }

    @CallSuper
    override fun onViewRecycled(holder: CandidateViewHolder) {
        holder.clear()
    }

}
