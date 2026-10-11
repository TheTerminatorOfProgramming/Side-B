package com.ttop.audiodeck.util.cursor

import android.database.AbstractCursor
import android.database.Cursor
import androidx.collection.LongSparseArray
import java.util.ArrayList

class SortedLongCursor(
    private val cursor: Cursor,
    order: LongArray?,
    columnName: String
) : AbstractCursor() {

    private var orderedPositions: ArrayList<Int> = ArrayList()
    private val missingIds: ArrayList<Long>

    init {
        missingIds = buildCursorPositionMapping(order, columnName)
    }

    private fun buildCursorPositionMapping(order: LongArray?, columnName: String): ArrayList<Long> {
        val missingIdsList = ArrayList<Long>()
        orderedPositions = ArrayList(cursor.count)

        val mapCursorPositions = LongSparseArray<Int>(cursor.count)
        val idPosition = cursor.getColumnIndex(columnName)

        if (cursor.moveToFirst()) {
            do {
                mapCursorPositions.put(cursor.getLong(idPosition), cursor.position)
            } while (cursor.moveToNext())

            if (order != null) {
                for (id in order) {
                    if (mapCursorPositions.containsKey(id)) {
                        orderedPositions.add(mapCursorPositions.get(id) ?: 0)
                        mapCursorPositions.remove(id)
                    } else {
                        missingIdsList.add(id)
                    }
                }
            }

            cursor.moveToFirst()
        }

        return missingIdsList
    }

    fun getMissingIds(): ArrayList<Long> = missingIds

    override fun close() {
        cursor.close()
        super.close()
    }

    override fun getCount(): Int = orderedPositions.size

    override fun getColumnNames(): Array<String> = cursor.columnNames

    override fun getString(column: Int): String = cursor.getString(column)

    override fun getShort(column: Int): Short = cursor.getShort(column)

    override fun getInt(column: Int): Int = cursor.getInt(column)

    override fun getLong(column: Int): Long = cursor.getLong(column)

    override fun getFloat(column: Int): Float = cursor.getFloat(column)

    override fun getDouble(column: Int): Double = cursor.getDouble(column)

    override fun isNull(column: Int): Boolean = cursor.isNull(column)

    override fun onMove(oldPosition: Int, newPosition: Int): Boolean {
        if (newPosition >= 0 && newPosition < count) {
            cursor.moveToPosition(orderedPositions[newPosition])
            return true
        }
        return false
    }
}
