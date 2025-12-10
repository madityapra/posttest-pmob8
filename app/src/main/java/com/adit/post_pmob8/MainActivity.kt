package com.adit.post_pmob8

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.adit.post_pmob8.data.Task
import com.adit.post_pmob8.data.TaskDatabase
import com.adit.post_pmob8.databinding.ActivityMainBinding
import com.adit.post_pmob8.databinding.DialogAddTaskBinding
import com.adit.post_pmob8.repository.TaskRepository
import com.adit.post_pmob8.ui.TaskAdapter
import com.adit.post_pmob8.ui.TaskViewModel
import com.adit.post_pmob8.ui.TaskViewModelFactory
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var taskAdapter: TaskAdapter

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModelFactory(TaskRepository(TaskDatabase.getDatabase(this).taskDao()))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupItemTouchHelper()

        taskViewModel.allTasks.observe(this) { tasks ->
            tasks?.let { 
                taskAdapter.submitList(it)
                if (it.isEmpty()) {
                    binding.rvTasks.visibility = View.GONE
                    binding.emptyStateLayout.visibility = View.VISIBLE
                } else {
                    binding.rvTasks.visibility = View.VISIBLE
                    binding.emptyStateLayout.visibility = View.GONE
                }
            }
        }

        binding.fabAddTask.setOnClickListener {
             showAddTaskDialog()
        }
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onItemClicked = {
                showEditTaskDialog(it)
            },
            onCheckboxClicked = { task, isChecked ->
                taskViewModel.update(task.copy(isCompleted = isChecked))
            }
        )
        binding.rvTasks.apply {
            adapter = taskAdapter
            layoutManager = LinearLayoutManager(this@MainActivity)
        }
    }

    private fun showAddTaskDialog() {
        val dialogBinding = DialogAddTaskBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        var selectedDeadline: Calendar = Calendar.getInstance()

        dialogBinding.btnPickDeadline.setOnClickListener {
            val calendar = Calendar.getInstance()
            val datePicker = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedDeadline.set(year, month, dayOfMonth)
                    val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
                    dialogBinding.tvSelectedDeadline.text = sdf.format(selectedDeadline.time)
                    dialogBinding.tvSelectedDeadline.visibility = View.VISIBLE
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePicker.show()
        }

        dialogBinding.btnSave.setOnClickListener {
            val title = dialogBinding.etTaskTitle.text.toString().trim()
            val description = dialogBinding.etTaskDescription.text.toString().trim()

            if (title.isEmpty()) {
                Toast.makeText(this, "Judul tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newTask = Task(
                title = title,
                description = description,
                deadline = selectedDeadline.timeInMillis,
                isCompleted = false
            )

            taskViewModel.insert(newTask)
            Toast.makeText(this, "Tugas berhasil ditambahkan", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showEditTaskDialog(task: Task) {
        val dialogBinding = DialogAddTaskBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        dialogBinding.etTaskTitle.setText(task.title)
        dialogBinding.etTaskDescription.setText(task.description)
        
        var selectedDeadline: Calendar = Calendar.getInstance()
        selectedDeadline.timeInMillis = task.deadline

        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
        dialogBinding.tvSelectedDeadline.text = sdf.format(selectedDeadline.time)
        dialogBinding.tvSelectedDeadline.visibility = View.VISIBLE

        dialogBinding.btnPickDeadline.setOnClickListener {
            val calendar = Calendar.getInstance()
            val datePicker = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedDeadline.set(year, month, dayOfMonth)
                    dialogBinding.tvSelectedDeadline.text = sdf.format(selectedDeadline.time)
                    dialogBinding.tvSelectedDeadline.visibility = View.VISIBLE
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePicker.show()
        }

        dialogBinding.btnSave.setOnClickListener {
            val title = dialogBinding.etTaskTitle.text.toString().trim()
            val description = dialogBinding.etTaskDescription.text.toString().trim()

            if (title.isEmpty()) {
                Toast.makeText(this, "Judul tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updatedTask = task.copy(
                title = title,
                description = description,
                deadline = selectedDeadline.timeInMillis
            )

            taskViewModel.update(updatedTask)
            Toast.makeText(this, "Tugas berhasil diperbarui", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupItemTouchHelper() {
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                return false // We don't want to support drag and drop
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val task = taskAdapter.currentList[position]
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Hapus Tugas")
                    .setMessage("Apakah Anda yakin ingin menghapus tugas ini?")
                    .setPositiveButton("Hapus") { _, _ ->
                        taskViewModel.delete(task)
                        Snackbar.make(binding.root, "Tugas dihapus", Snackbar.LENGTH_LONG)
                            .setAction("Urungkan") { 
                                taskViewModel.insert(task)
                            }.show()
                    }
                    .setNegativeButton("Batal") { _, _ ->
                        taskAdapter.notifyItemChanged(position) // Revert the swipe
                    }
                    .show()
            }
        }

        val itemTouchHelper = ItemTouchHelper(itemTouchHelperCallback)
        itemTouchHelper.attachToRecyclerView(binding.rvTasks)
    }
}
