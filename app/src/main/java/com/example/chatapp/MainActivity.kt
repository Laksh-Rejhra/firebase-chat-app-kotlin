package com.example.chatapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chatapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var adapter: UserAdapter
    private val userList = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        adapter = UserAdapter(userList) { clickedUser ->
            val intent = Intent(this, ChatActivity::class.java).apply {
                putExtra("receiverUid", clickedUser.uid)
                putExtra("receiverName", clickedUser.name)
            }
            startActivity(intent)
        }

        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = adapter

        binding.btnLogout.setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        loadUsers(currentUid)
    }

    private fun loadUsers(currentUid: String) {
        database.reference.child("users")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val tempList = mutableListOf<User>()
                    for (child in snapshot.children) {
                        val user = child.getValue(User::class.java)
                        if (user != null && user.uid != currentUid) {
                            tempList.add(user)
                        }
                    }

                    userList.clear()
                    userList.addAll(tempList)
                    adapter.notifyDataSetChanged()

                    userList.forEachIndexed { index, user ->
                        val roomId = if (currentUid < user.uid) {
                            "${currentUid}_${user.uid}"
                        } else {
                            "${user.uid}_${currentUid}"
                        }

                        database.reference.child("chats").child(roomId)
                            .orderByChild("timestamp")
                            .limitToLast(1)
                            .addValueEventListener(object : ValueEventListener {
                                override fun onDataChange(msgSnap: DataSnapshot) {
                                    var lastText = "No messages yet"
                                    for (m in msgSnap.children) {
                                        lastText = m.getValue(Message::class.java)?.text ?: lastText
                                    }
                                    if (index < userList.size && userList[index].uid == user.uid) {
                                        userList[index] = user.copy(lastMessage = lastText)
                                        adapter.notifyItemChanged(index)
                                    }
                                }

                                override fun onCancelled(error: DatabaseError) {}
                            })
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(
                        this@MainActivity,
                        "Failed to load users: ${error.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
}