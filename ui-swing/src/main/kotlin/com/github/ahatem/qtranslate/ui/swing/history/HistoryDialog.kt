package com.github.ahatem.qtranslate.ui.swing.history

import com.formdev.flatlaf.util.UIScale
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.Frame
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer

class HistoryDialog(owner: Frame) : JDialog(null as Frame?, false) {

    private var state: HistoryDialogState? = null

    /** What the table shows: [state]'s entries narrowed by the search field. */
    private var visibleEntries: List<HistoryEntryState> = emptyList()

    private val searchField = JTextField()

    private val tableModel = HistoryTableModel()
    private val table = JTable(tableModel).apply {
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        rowHeight = UIScale.scale(28)
        showHorizontalLines = true
        showVerticalLines = false
        tableHeader.reorderingAllowed = false
        fillsViewportHeight = true
        intercellSpacing = java.awt.Dimension(12, 0)
    }

    private val scrollPane = JScrollPane(table)
    private val emptyLabel = JLabel("", SwingConstants.CENTER).apply {
        foreground = UIManager.getColor("Label.disabledForeground")
    }

    private val cardPanel = JPanel(java.awt.CardLayout())

    private val clearAllButton = JButton()
    private val deleteButton = JButton()
    private val closeButton = JButton()

    init {
        com.github.ahatem.qtranslate.ui.swing.shared.util.AppIcons.applyTo(this)
        defaultCloseOperation = HIDE_ON_CLOSE
        isResizable = true

        val centerRenderer = DefaultTableCellRenderer().apply {
            horizontalAlignment = SwingConstants.CENTER
        }

        cardPanel.add(emptyLabel, "empty")
        cardPanel.add(scrollPane, "table")

        val buttonPanel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            add(clearAllButton)
            add(Box.createHorizontalStrut(UIScale.scale(8)))
            add(deleteButton)
            add(Box.createHorizontalGlue())
            add(closeButton)
        }
        closeButton.putClientProperty("JButton.buttonType", "default")

        contentPane = JPanel(BorderLayout(0, 12)).apply {
            border = BorderFactory.createEmptyBorder(16, 16, 16, 16)
            add(searchField, BorderLayout.NORTH)
            add(cardPanel, BorderLayout.CENTER)
            add(buttonPanel, BorderLayout.SOUTH)
        }

        table.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) {
                    val row = table.rowAtPoint(e.point)
                    if (row >= 0) restoreRow(row)
                }
            }
        })

        clearAllButton.addActionListener {
            state?.onClearAll?.invoke()
        }
        deleteButton.isEnabled = false
        deleteButton.addActionListener { deleteSelected() }
        table.selectionModel.addListSelectionListener {
            deleteButton.isEnabled = table.selectedRow >= 0
        }
        table.getInputMap(JComponent.WHEN_FOCUSED)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteHistoryEntry")
        table.actionMap.put("deleteHistoryEntry", object : AbstractAction() {
            override fun actionPerformed(e: java.awt.event.ActionEvent) = deleteSelected()
        })
        table.getInputMap(JComponent.WHEN_FOCUSED)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "restoreHistoryEntry")
        table.actionMap.put("restoreHistoryEntry", object : AbstractAction() {
            override fun actionPerformed(e: java.awt.event.ActionEvent) {
                if (table.selectedRow >= 0) restoreRow(table.selectedRow)
            }
        })

        searchField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent) = applyFilter()
            override fun removeUpdate(e: DocumentEvent) = applyFilter()
            override fun changedUpdate(e: DocumentEvent) = applyFilter()
        })
        closeButton.addActionListener {
            isVisible = false
        }

        table.model.addTableModelListener {
            applyColumnRenderers(centerRenderer)
        }
    }

    fun render(newState: HistoryDialogState) {
        state = newState

        title = newState.title
        tableModel.setColumns(
            newState.columnDate,
            newState.columnSource,
            newState.columnTranslation,
            newState.columnLanguages,
            newState.columnService
        )
        searchField.putClientProperty("JTextField.placeholderText", newState.searchPlaceholder)
        searchField.putClientProperty("JTextField.showClearButton", true)
        applyFilter()

        clearAllButton.text = newState.clearAllLabel
        clearAllButton.isEnabled = newState.entries.isNotEmpty()
        deleteButton.text = newState.deleteLabel
        closeButton.text = newState.closeLabel
        table.toolTipText = newState.restoreTooltip

        if (!isVisible) {
            pack()
            minimumSize = Dimension(UIScale.scale(640), UIScale.scale(400))
            preferredSize = Dimension(UIScale.scale(760), UIScale.scale(480))
            pack()
            setLocationRelativeTo(owner)
        }
    }

    private fun applyFilter() {
        val current = state ?: return
        visibleEntries = filterHistoryEntries(current.entries, searchField.text)
        tableModel.setEntries(visibleEntries)

        emptyLabel.text = if (current.entries.isEmpty()) current.emptyMessage else current.noMatchesMessage
        val card = if (visibleEntries.isEmpty()) "empty" else "table"
        (cardPanel.layout as java.awt.CardLayout).show(cardPanel, card)
        deleteButton.isEnabled = table.selectedRow >= 0
    }

    private fun restoreRow(row: Int) {
        val entry = visibleEntries.getOrNull(row) ?: return
        state?.onEntrySelected?.invoke(entry.snapshot)
    }

    private fun deleteSelected() {
        val row = table.selectedRow
        val entry = visibleEntries.getOrNull(row) ?: return
        state?.onDelete?.invoke(entry.snapshot)
    }

    private fun applyColumnRenderers(centerRenderer: DefaultTableCellRenderer) {
        if (table.columnCount < 5) return
        table.columnModel.getColumn(0).apply { preferredWidth = UIScale.scale(110); maxWidth = UIScale.scale(140); cellRenderer = centerRenderer }
        table.columnModel.getColumn(1).preferredWidth = UIScale.scale(220)
        table.columnModel.getColumn(2).preferredWidth = UIScale.scale(220)
        table.columnModel.getColumn(3).apply { preferredWidth = UIScale.scale(90); maxWidth = UIScale.scale(120); cellRenderer = centerRenderer }
        table.columnModel.getColumn(4).apply { preferredWidth = UIScale.scale(100); maxWidth = UIScale.scale(140); cellRenderer = centerRenderer }
    }

    private class HistoryTableModel : AbstractTableModel() {

        private var columns = arrayOf("", "", "", "", "")
        private var entries: List<HistoryEntryState> = emptyList()

        fun setColumns(date: String, source: String, translation: String, languages: String, service: String) {
            columns = arrayOf(date, source, translation, languages, service)
            fireTableStructureChanged()
        }

        fun setEntries(newEntries: List<HistoryEntryState>) {
            entries = newEntries
            fireTableDataChanged()
        }

        override fun getRowCount() = entries.size
        override fun getColumnCount() = columns.size
        override fun getColumnName(col: Int) = columns[col]
        override fun isCellEditable(row: Int, col: Int) = false

        override fun getValueAt(row: Int, col: Int): Any {
            val e = entries[row]
            return when (col) {
                0 -> e.date
                1 -> e.sourceText
                2 -> e.translatedText
                3 -> e.languages
                4 -> e.service
                else -> ""
            }
        }
    }
}
