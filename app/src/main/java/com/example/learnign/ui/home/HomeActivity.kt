package com.example.learnign.ui.home

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.learnign.R
import com.example.learnign.databinding.ActivityHomeBinding

class HomeActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityHomeBinding
    private var currentFragment: Fragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        
        setupBottomNavigation()

        if (savedInstanceState == null) {
            loadFragment(AudioFragment.newInstance())
        }
    }
    
    private fun setupBottomNavigation() {
        binding.btnAddVoiceList.setOnClickListener {
            loadFragment(AudioFragment.newInstance())
        }
        
        binding.btnAddVoiceNote.setOnClickListener {
            loadFragment(RecorderFragment.newInstance())
        }
        
        binding.btnAddProfile.setOnClickListener {
            loadFragment(ProfileFragment.newInstance())
        }
    }
    
    private fun loadFragment(fragment: Fragment) {
        val fragmentManager = supportFragmentManager
        val fragmentTransaction = fragmentManager.beginTransaction()
        fragmentTransaction.replace(R.id.mainContainer, fragment)
        fragmentTransaction.commit()
        currentFragment = fragment
    }
}