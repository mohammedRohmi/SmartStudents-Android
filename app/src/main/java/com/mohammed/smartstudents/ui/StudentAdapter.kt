package com.mohammed.smartstudents.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.PhotoStorage
import com.mohammed.smartstudents.data.Student
import com.mohammed.smartstudents.databinding.ItemStudentBinding

/**
 * RecyclerView adapter displaying student name, ID, major, and optional photo.
 */
class StudentAdapter(
    private val onStudentClick: (Student) -> Unit
) : ListAdapter<Student, StudentAdapter.StudentViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
        val binding = ItemStudentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return StudentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class StudentViewHolder(
        private val binding: ItemStudentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(student: Student) {
            binding.tvStudentName.text = student.fullName
            binding.tvStudentMeta.text = binding.root.context.getString(
                R.string.student_meta_format,
                student.studentId,
                student.major
            )
            PhotoStorage.bindPhoto(binding.ivStudentAvatar, student.photoPath, defaultPaddingDp = 8)
            binding.root.setOnClickListener { onStudentClick(student) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Student>() {
            override fun areItemsTheSame(oldItem: Student, newItem: Student): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: Student, newItem: Student): Boolean {
                return oldItem == newItem
            }
        }
    }
}
