package com.srautoclick.data

import android.content.Context
import com.srautoclick.engine.ClickTarget
import com.srautoclick.engine.SwipeTarget
import com.srautoclick.engine.TapTarget
import com.srautoclick.model.Configuration

class TargetManager(private val context: Context) {
    companion object {
        const val PAGE_SIZE = 12
    }

    val targets = mutableListOf<ClickTarget>()
    var currentPage: Int = 1
        private set

    fun pageCount(): Int {
        if (targets.isEmpty()) return 1
        return (targets.size + PAGE_SIZE - 1) / PAGE_SIZE
    }

    fun pageStart(): Int = ((currentPage - 1) * PAGE_SIZE).coerceIn(0, targets.size)

    fun pageEnd(): Int = minOf(targets.size, currentPage * PAGE_SIZE)

    fun pageTargets(): List<ClickTarget> {
        if (targets.isEmpty()) return emptyList()
        val start = pageStart()
        val end = pageEnd()
        if (start >= end) return emptyList()
        return targets.subList(start, end).toList()
    }

    fun nextPage() {
        if (currentPage < pageCount()) currentPage++
    }

    fun prevPage() {
        if (currentPage > 1) currentPage--
    }

    fun goToPage(page: Int) {
        if (page in 1..pageCount()) currentPage = page
    }

    fun addTap(x: Int, y: Int, delayValue: Int, delayUnit: Int, radius: Int = TapTarget.DEFAULT_RADIUS): TapTarget {
        val target = TapTarget(x, y, radius).apply {
            index = targets.size
            setDelay(delayValue, delayUnit)
        }
        targets.add(target)
        currentPage = pageCount()
        return target
    }

    fun addSwipe(
        x1: Int,
        y1: Int,
        x2: Int,
        y2: Int,
        duration: Int,
        delayValue: Int,
        delayUnit: Int
    ): SwipeTarget {
        val target = SwipeTarget(x1, y1, x2, y2, duration).apply {
            index = targets.size
            setDelay(delayValue, delayUnit)
        }
        targets.add(target)
        currentPage = pageCount()
        return target
    }

    fun removeLast() {
        if (targets.isNotEmpty()) {
            targets.removeAt(targets.lastIndex)
            if (currentPage > pageCount()) currentPage = pageCount()
        }
    }

    fun load(config: Configuration) {
        targets.clear()
        val models = TargetStore.load(context, config.id)
        for (model in models) {
            val target: ClickTarget = if (model.type == 0) {
                TapTarget(model.xPos, model.yPos, TapTarget.DEFAULT_RADIUS)
            } else {
                SwipeTarget(model.xPos, model.yPos, model.xPos1, model.yPos1, model.duration)
            }
            target.setDelay(model.delayValue, model.delayUnit)
            target.index = targets.size
            targets.add(target)
        }
        currentPage = 1
    }

    fun save(configId: Int) {
        TargetStore.save(context, configId, targets.map { it.toModel() })
    }
}
