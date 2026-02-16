package com.example.learnign.ui.auth

import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.learnign.R
import com.example.learnign.repository.AuthRepository
import com.example.learnign.viewmodel.SignUpViewModel

class AuthActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)

        val signInBtn = findViewById<Button>(R.id.btnSignIn)
        val signUpBtn = findViewById<Button>(R.id.btnSignUp)

        if (savedInstanceState == null) {
            openFragment(SignInFragment())
            selectTab(signInBtn, signUpBtn)
        }

        signInBtn.setOnClickListener {
            openFragment(SignInFragment())
            selectTab(signInBtn, signUpBtn)
        }

        signUpBtn.setOnClickListener {
            openFragment(SignUpFragment())
            selectTab(signUpBtn, signInBtn)
        }
    }

    private fun openFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authContainer, fragment)
            .commit()
    }

    private fun selectTab(selected: Button, unSelected: Button) {
        selected.setTextColor(
            ContextCompat.getColor(this, R.color.tab_selected)
        )
        unSelected.setTextColor(
            ContextCompat.getColor(this, R.color.tab_unselected)
        )
    }
}