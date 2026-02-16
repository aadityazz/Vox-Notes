package com.example.learnign.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.activityViewModels
import com.example.learnign.R
import com.example.learnign.data.AppUtils
import com.example.learnign.data.PreferenceManager
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.UserRepository
import com.example.learnign.ui.home.HomeActivity
import com.example.learnign.viewmodel.AuthViewModelFactory
import com.example.learnign.viewmodel.SignInViewModel
import com.google.firebase.auth.FirebaseUser

class SignInFragment : Fragment() {

    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var signInBtn: Button
    private lateinit var user: FirebaseUser
    private lateinit var error: String
    private lateinit var preferenceManager: PreferenceManager

    private val authRepository by lazy { AuthRepository() }
    private val userRepository by lazy { UserRepository() }

    private val viewModel: SignInViewModel by activityViewModels{
        AuthViewModelFactory(authRepository, userRepository)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_sign_in, container, false)

        preferenceManager = PreferenceManager(requireContext())

        email = view.findViewById(R.id.email_signin)
        password = view.findViewById(R.id.password_signin)
        signInBtn = view.findViewById(R.id.sign_in_btn)

        viewModel.email.observe(viewLifecycleOwner) {
            if (email.text.toString() != it) {
                email.setText(it)
                email.setSelection(it.length)
            }
        }

        viewModel.password.observe(viewLifecycleOwner) {
            if (password.text.toString() != it) {
                password.setText(it)
                password.setSelection(it.length)
            }
        }

        viewModel.error.observe(viewLifecycleOwner) {
            if(it != null){
                error = it
                 showAlert(error)
            }
        }

        viewModel.user.observe(viewLifecycleOwner){
            if(it!=null){
                user = it

                preferenceManager.putBoolean(AppUtils.KEY_IS_LOGGED_IN, true)
                preferenceManager.putString(AppUtils.LOGGED_IN_UID, user.uid)

                startActivity(
                    Intent(requireContext(), HomeActivity::class.java)
                )
            }
        }

        signInBtn.setOnClickListener {
            viewModel.signIn(email.text.toString(), password.text.toString())
        }

        return view
    }

    fun showAlert(message : String){
        AlertDialog.Builder(requireContext(), R.style.Theme_Aesthetic_Dialog_Alert)
            .setTitle("Login Failed")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .create()
            .also { dialog ->
                dialog.show()
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(requireContext().getColor(android.R.color.white))
            }
    }
}
