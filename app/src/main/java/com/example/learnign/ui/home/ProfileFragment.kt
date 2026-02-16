package com.example.learnign.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.example.learnign.R
import com.example.learnign.data.AppUtils
import com.example.learnign.data.PreferenceManager
import com.example.learnign.model.UserDetails
import com.example.learnign.repository.RecorderRepository
import com.example.learnign.repository.UserRepository
import com.example.learnign.ui.editprofile.EditProfileActivity
import com.example.learnign.ui.auth.AuthActivity
import com.example.learnign.viewmodel.ProfileViewModel
import com.example.learnign.viewmodel.ProfileViewModelFactory
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

/**
 * Fragment to display user profile
 */
class ProfileFragment : Fragment() {

    private val userRepository by lazy {UserRepository()}
    private val recordingRepository by lazy { RecorderRepository() }

    private lateinit var preferenceManager : PreferenceManager
    private var userProfile: UserDetails? = null

    private lateinit var logoutBtn : Button
    private lateinit var tvName : TextView
    private lateinit var tvEmail : TextView
    private lateinit var tvRecordingCount : TextView
    private lateinit var editProfileBtn : Button
    private lateinit var tvJoined : TextView
    private lateinit var imgProfile : ImageView
    private var cameraImageUri: Uri? = null

    private val viewModel : ProfileViewModel by activityViewModels{
        ProfileViewModelFactory(userRepository, recordingRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        logoutBtn = view.findViewById(R.id.btnLogout)
        tvName = view.findViewById(R.id.tvName)
        tvEmail = view.findViewById(R.id.tvEmail)
        tvRecordingCount = view.findViewById(R.id.tvRecordingCount)
        tvJoined = view.findViewById(R.id.tvJoined)
        editProfileBtn = view.findViewById(R.id.btnEditProfile)
        imgProfile = view.findViewById(R.id.imgProfile)

        logoutBtn.setOnClickListener {
            proceedLogout()
        }

        editProfileBtn.setOnClickListener {
            val intent = Intent(requireContext(), EditProfileActivity::class.java)
            editProfileLauncher.launch(intent)
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        preferenceManager = PreferenceManager(requireContext())

        viewModel.userDetails.observe(viewLifecycleOwner){
            if(it!=null){
                userProfile = it
                setProfileData()
            }
        }

        viewModel.numberOfUploads.observe(viewLifecycleOwner) {
            if(it!=null){
                if(it > 0){
                    tvRecordingCount.text = "$it Uploaded"
                } else {
                    tvRecordingCount.text = "No Uploads"
                }
            } else {
                tvRecordingCount.text = "No Uploads"
            }
        }

        val uid = preferenceManager.getString(AppUtils.LOGGED_IN_UID)
        if (!uid.isNullOrEmpty()){
            viewModel.getUserDetails(uid.toString())
        }

    }

    @SuppressLint("SetTextI18n")
    fun setProfileData(){
        userProfile?.let { user ->
            val calendar = Calendar.getInstance()

            calendar.timeInMillis = user.createdAt
            val year = calendar.get(Calendar.YEAR)

            tvJoined.text = year.toString()

            tvName.text = userProfile!!.name.toString()
            tvEmail.text = userProfile!!.email.toString()
            tvRecordingCount.text = "No Uploads"

            user.profileImage?.let { imageUrl ->
                if (imageUrl.isNotEmpty()) {
                    Glide.with(this)
                        .load(imageUrl)
                        .circleCrop()
                        .placeholder(R.drawable.ic_profile_placeholder)
                        .into(imgProfile)
                } else {
                    imgProfile.setImageResource(R.drawable.ic_profile_placeholder)
                }
            } ?: run {
                imgProfile.setImageResource(R.drawable.ic_profile_placeholder)
            }
        }

    }

    fun proceedLogout() {
        AlertDialog.Builder(requireContext(), R.style.Theme_Aesthetic_Dialog_Alert)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setCancelable(false)
            .setPositiveButton("Yes") { dialog, _ ->

                preferenceManager.putBoolean(AppUtils.KEY_IS_LOGGED_IN, false)
                preferenceManager.putString(AppUtils.LOGGED_IN_UID, "")

                val intent = Intent(requireContext(), AuthActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)

                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .also { dialog ->
                dialog.show()

                dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(requireContext().getColor(android.R.color.white))
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(requireContext().getColor(android.R.color.white))
            }
    }

    private val editProfileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uid = preferenceManager.getString(AppUtils.LOGGED_IN_UID)
            if (!uid.isNullOrEmpty()) {
                viewModel.getUserDetails(uid)
            }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance() = ProfileFragment()
    }
}