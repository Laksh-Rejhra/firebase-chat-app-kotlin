package com.example.chatapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chatapp.databinding.ActivityChatBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var adapter: MessageAdapter
    private val messageList = mutableListOf<Message>()

    private lateinit var currentUid: String
    private lateinit var receiverUid: String
    private lateinit var chatRoomId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        currentUid = auth.currentUser?.uid ?: run {
            finish()
            return
        }

        receiverUid = intent.getStringExtra("receiverUid") ?: run {
            finish()
            return
        }

        val receiverName = intent.getStringExtra("receiverName") ?: "Chat"
        binding.tvChatTitle.text = receiverName

        // Dono users ke liye same consistent chatRoomId banti hai
        chatRoomId = if (currentUid < receiverUid) {
            "${currentUid}_${receiverUid}"
        } else {
            "${receiverUid}_${currentUid}"
        }

        adapter = MessageAdapter(messageList, currentUid)
        binding.rvMessages.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        binding.rvMessages.adapter = adapter

        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
                binding.etMessage.text.clear()
            }
        }

        listenForMessages()
    }

    private fun sendMessage(text: String) {
        val msgRef = database.reference.child("chats").child(chatRoomId).push()
        val msgId = msgRef.key ?: return

        val message = Message(
            messageId = msgId,
            senderId = currentUid,
            receiverId = receiverUid,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        msgRef.setValue(message)
            .addOnFailureListener { e ->
                Toast.makeText(this, "Send failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenForMessages() {
        database.reference.child("chats").child(chatRoomId)
            .orderByChild("timestamp")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    messageList.clear()
                    for (child in snapshot.children) {
                        val msg = child.getValue(Message::class.java)
                        if (msg != null) {
                            messageList.add(msg)
                        }
                    }
                    adapter.notifyDataSetChanged()
                    if (messageList.isNotEmpty()) {
                        binding.rvMessages.scrollToPosition(messageList.size - 1)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(
                        this@ChatActivity,
                        "Error loading messages: ${error.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
}