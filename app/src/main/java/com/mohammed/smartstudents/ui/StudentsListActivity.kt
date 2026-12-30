package com.mohammed.smartstudents.ui

import android.content.Intent
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.PhotoStorage
import com.mohammed.smartstudents.data.SessionManager
import com.mohammed.smartstudents.data.Student
import com.mohammed.smartstudents.data.StudentSortOption
import com.mohammed.smartstudents.databinding.ActivityStudentsListBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar

/**
 * 05 - Students List Screen
 * RecyclerView populated from SQLite with:
 *  - Real-time search (name, ID, major)
 *  - Filter chips by major
 *  - Sort menu (Name, GPA, Student ID, Date Added)
 *  - Swipe right to Edit, Swipe left to Delete with Snackbar UNDO
 */
class StudentsListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentsListBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var studentAdapter: StudentAdapter

    private var selectedMajorFilter: String? = null
    private var selectedSortOption: StudentSortOption = StudentSortOption.DEFAULT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentsListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnToolbarAdd.setOnClickListener {
            val intent = Intent(this, AddEditStudentActivity::class.java).apply {
                putExtra(AddEditStudentActivity.EXTRA_MODE, AddEditStudentActivity.MODE_ADD)
            }
            startActivity(intent)
        }

        binding.btnToolbarSort.setOnClickListener { showSortDialog() }

        studentAdapter = StudentAdapter { student ->
            val intent = Intent(this, StudentDetailsActivity::class.java).apply {
                putExtra(StudentDetailsActivity.EXTRA_STUDENT_DB_ID, student.id)
            }
            startActivity(intent)
        }

        binding.rvStudents.apply {
            layoutManager = LinearLayoutManager(this@StudentsListActivity)
            adapter = studentAdapter
            setHasFixedSize(false)
        }

        setupMajorFilterChips()
        setupSwipeActions()

        binding.etSearch.doAfterTextChanged {
            loadStudents()
        }
    }

    override fun onResume() {
        super.onResume()
        loadStudents()
    }

    private fun setupMajorFilterChips() {
        val chipGroup = binding.chipGroupMajors
        chipGroup.removeAllViews()

        val allChip = createFilterChip(getString(R.string.filter_all), tagValue = null)
        allChip.isChecked = true
        chipGroup.addView(allChip)

        val majors = resources.getStringArray(R.array.majors_list)
        for (major in majors) {
            chipGroup.addView(createFilterChip(major, tagValue = major))
        }

        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            selectedMajorFilter = chip?.tag as? String
            loadStudents()
        }
    }

    private fun createFilterChip(label: String, tagValue: String?): Chip {
        return Chip(this, null, com.google.android.material.R.attr.chipStyle).apply {
            id = View.generateViewId()
            text = label
            tag = tagValue
            isCheckable = true
            isCheckedIconVisible = false
            setChipBackgroundColorResource(R.color.chip_bg_state)
            setTextColor(ContextCompat.getColorStateList(this@StudentsListActivity, R.color.chip_text_state))
            setChipStrokeColorResource(R.color.stroke_gray)
            chipStrokeWidth = resources.displayMetrics.density
            chipCornerRadius = 20f * resources.displayMetrics.density
            textSize = 13f
        }
    }

    private fun showSortDialog() {
        val options = arrayOf(
            getString(R.string.sort_default),
            getString(R.string.sort_name_asc),
            getString(R.string.sort_name_desc),
            getString(R.string.sort_gpa_desc),
            getString(R.string.sort_gpa_asc),
            getString(R.string.sort_id_asc)
        )
        val sortValues = StudentSortOption.entries.toTypedArray()
        val currentIndex = sortValues.indexOf(selectedSortOption).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle(R.string.sort_title)
            .setSingleChoiceItems(options, currentIndex) { dialog, which ->
                selectedSortOption = sortValues[which]
                loadStudents()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun setupSwipeActions() {
        val editBg = ColorDrawable(ContextCompat.getColor(this, R.color.swipe_edit_bg))
        val deleteBg = ColorDrawable(ContextCompat.getColor(this, R.color.swipe_delete_bg))
        val editIcon = ContextCompat.getDrawable(this, R.drawable.ic_edit)
        val deleteIcon = ContextCompat.getDrawable(this, R.drawable.ic_delete)

        val callback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION || position >= studentAdapter.itemCount) return
                val student = studentAdapter.currentList[position]

                if (direction == ItemTouchHelper.RIGHT) {
                    // Reset row visual & open Edit screen
                    studentAdapter.notifyItemChanged(position)
                    val intent = Intent(this@StudentsListActivity, AddEditStudentActivity::class.java).apply {
                        putExtra(AddEditStudentActivity.EXTRA_MODE, AddEditStudentActivity.MODE_EDIT)
                        putExtra(AddEditStudentActivity.EXTRA_STUDENT_DB_ID, student.id)
                    }
                    startActivity(intent)
                } else if (direction == ItemTouchHelper.LEFT) {
                    deleteStudentWithUndo(student)
                }
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                val itemBottom = itemView.bottom - bottomMargin
                val iconMargin = (itemBottom - itemView.top - (editIcon?.intrinsicHeight ?: 0)) / 2

                if (dX > 0) {
                    editBg.setBounds(itemView.left, itemView.top, itemView.left + dX.toInt(), itemBottom)
                    editBg.draw(c)
                    editIcon?.let { icon ->
                        val top = itemView.top + iconMargin
                        val left = itemView.left + iconMargin
                        icon.setBounds(left, top, left + icon.intrinsicWidth, top + icon.intrinsicHeight)
                        icon.draw(c)
                    }
                } else if (dX < 0) {
                    deleteBg.setBounds(itemView.right + dX.toInt(), itemView.top, itemView.right, itemBottom)
                    deleteBg.draw(c)
                    deleteIcon?.let { icon ->
                        val top = itemView.top + iconMargin
                        val right = itemView.right - iconMargin
                        icon.setBounds(right - icon.intrinsicWidth, top, right, top + icon.intrinsicHeight)
                        icon.draw(c)
                    }
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        ItemTouchHelper(callback).attachToRecyclerView(binding.rvStudents)
    }

    private fun deleteStudentWithUndo(student: Student) {
        if (!dbHelper.deleteStudent(student.id)) {
            Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            loadStudents()
            return
        }
        loadStudents()

        var undone = false
        Snackbar.make(
            binding.root,
            getString(R.string.student_deleted_undo, student.fullName),
            Snackbar.LENGTH_LONG
        )
            .setAction(R.string.action_undo) {
                undone = true
                dbHelper.restoreStudent(student)
                loadStudents()
                Toast.makeText(
                    this,
                    getString(R.string.student_restored, student.fullName),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addCallback(object : Snackbar.Callback() {
                override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                    if (!undone && student.studentId != sessionManager.getLoggedInStudentId()) {
                        PhotoStorage.deletePhotoFile(student.photoPath)
                    }
                }
            })
            .show()
    }

    private fun loadStudents() {
        val query = binding.etSearch.text?.toString().orEmpty()
        val students = dbHelper.queryStudents(query, selectedMajorFilter, selectedSortOption)
        studentAdapter.submitList(students)
        if (students.isEmpty()) {
            binding.rvStudents.visibility = View.GONE
            binding.emptyState.visibility = View.VISIBLE
        } else {
            binding.rvStudents.visibility = View.VISIBLE
            binding.emptyState.visibility = View.GONE
        }
    }
}
