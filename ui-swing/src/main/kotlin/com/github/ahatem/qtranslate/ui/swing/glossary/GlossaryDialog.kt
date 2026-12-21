package com.github.ahatem.qtranslate.ui.swing.glossary

import com.formdev.flatlaf.util.UIScale
import com.github.ahatem.qtranslate.core.glossary.GlossaryTerm
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.Frame
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JDialog
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTable
import javax.swing.JTextArea
import javax.swing.ListSelectionModel
import javax.swing.UIManager
import javax.swing.table.AbstractTableModel

/** The words of the glossary editor, resolved by the caller. */
data class GlossaryDialogStrings(
    val title: String,
    val columnSource: String,
    val columnTarget: String,
    val columnLanguage: String,
    val hint: String,
    val add: String,
    val delete: String,
    val save: String,
    val close: String,
)

/**
 * Edits the pinned terms of the personal glossary. Edits stay in the dialog until Save hands the
 * whole list to [onSave]; rows without both a source and a target are dropped there.
 */
class GlossaryDialog(
    private val parentFrame: Frame,
    private val onSave: (List<GlossaryTerm>) -> Unit,
) : JDialog(null as Frame?, false) {

    private val model = GlossaryTableModel()
    private val table = JTable(model).apply {
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        rowHeight = UIScale.scale(28)
        tableHeader.reorderingAllowed = false
        fillsViewportHeight = true
        putClientProperty("terminateEditOnFocusLost", true)
    }
    // A text area rather than a label, so the hint wraps to the dialog's width.
    private val hintLabel = JTextArea().apply {
        isEditable = false
        isFocusable = false
        lineWrap = true
        wrapStyleWord = true
        isOpaque = false
        border = null
        font = UIManager.getFont("Label.font")
        foreground = UIManager.getColor("Label.disabledForeground")
    }
    private val addButton = JButton()
    private val deleteButton = JButton()
    private val saveButton = JButton()
    private val closeButton = JButton()

    init {
        com.github.ahatem.qtranslate.ui.swing.shared.util.AppIcons.applyTo(this)
        defaultCloseOperation = HIDE_ON_CLOSE
        isResizable = true

        val buttons = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            add(addButton)
            add(Box.createHorizontalStrut(UIScale.scale(8)))
            add(deleteButton)
            add(Box.createHorizontalGlue())
            add(saveButton)
            add(Box.createHorizontalStrut(UIScale.scale(8)))
            add(closeButton)
        }
        saveButton.putClientProperty("JButton.buttonType", "default")

        contentPane = JPanel(BorderLayout(0, 12)).apply {
            border = BorderFactory.createEmptyBorder(16, 16, 16, 16)
            add(hintLabel, BorderLayout.NORTH)
            add(JScrollPane(table), BorderLayout.CENTER)
            add(buttons, BorderLayout.SOUTH)
        }

        deleteButton.isEnabled = false
        table.selectionModel.addListSelectionListener { deleteButton.isEnabled = table.selectedRow >= 0 }

        addButton.addActionListener {
            stopEditing()
            model.addRow()
            val row = model.rowCount - 1
            table.setRowSelectionInterval(row, row)
            table.editCellAt(row, 0)
            table.editorComponent?.requestFocusInWindow()
        }
        deleteButton.addActionListener {
            stopEditing()
            val row = table.selectedRow
            if (row >= 0) model.removeRow(row)
        }
        saveButton.addActionListener {
            stopEditing()
            onSave(model.terms())
            isVisible = false
        }
        closeButton.addActionListener { isVisible = false }
    }

    /** Shows the editor with [terms], replacing any unsaved edits from an earlier opening. */
    fun open(terms: List<GlossaryTerm>, strings: GlossaryDialogStrings) {
        title = strings.title
        hintLabel.text = strings.hint
        addButton.text = strings.add
        deleteButton.text = strings.delete
        saveButton.text = strings.save
        closeButton.text = strings.close
        model.setColumns(strings.columnSource, strings.columnTarget, strings.columnLanguage)
        model.setTerms(terms)

        if (!isVisible) {
            minimumSize = Dimension(UIScale.scale(520), UIScale.scale(360))
            preferredSize = Dimension(UIScale.scale(640), UIScale.scale(440))
            pack()
            setLocationRelativeTo(parentFrame)
        }
        isVisible = true
        toFront()
    }

    private fun stopEditing() {
        if (table.isEditing) table.cellEditor?.stopCellEditing()
    }

    private class GlossaryTableModel : AbstractTableModel() {
        private var columns = arrayOf("", "", "")
        private val rows = mutableListOf<Array<String>>()

        fun setColumns(source: String, target: String, language: String) {
            columns = arrayOf(source, target, language)
            fireTableStructureChanged()
        }

        fun setTerms(terms: List<GlossaryTerm>) {
            rows.clear()
            terms.forEach { rows += arrayOf(it.source, it.target, it.targetLanguage) }
            fireTableDataChanged()
        }

        fun addRow() {
            rows += arrayOf("", "", "")
            fireTableRowsInserted(rows.size - 1, rows.size - 1)
        }

        fun removeRow(row: Int) {
            rows.removeAt(row)
            fireTableRowsDeleted(row, row)
        }

        fun terms(): List<GlossaryTerm> = rows.map { GlossaryTerm(it[0], it[1], it[2]) }

        override fun getRowCount() = rows.size
        override fun getColumnCount() = columns.size
        override fun getColumnName(column: Int) = columns[column]
        override fun isCellEditable(row: Int, column: Int) = true
        override fun getValueAt(row: Int, column: Int): Any = rows[row][column]
        override fun setValueAt(value: Any?, row: Int, column: Int) {
            rows[row][column] = value?.toString().orEmpty()
            fireTableCellUpdated(row, column)
        }
    }
}
