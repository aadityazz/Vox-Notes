package com.example.learnign.ui.editprofile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.observe
import com.bumptech.glide.Glide
import com.example.learnign.R
import com.example.learnign.data.AppUtils
import com.example.learnign.data.PreferenceManager
import com.example.learnign.repository.AuthRepository
import com.example.learnign.repository.UserRepository
import com.example.learnign.viewmodel.EditProfileViewModel
import com.example.learnign.viewmodel.EditProfileViewModelFactory
import com.example.learnign.viewmodel.ProfileViewModel
import com.example.learnign.viewmodel.ProfileViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class EditProfileActivity : AppCompatActivity() {

    private lateinit var preferenceManager: PreferenceManager

    private lateinit var btnBack: ImageView
    private lateinit var imgProfile: ImageView
    private lateinit var imgEditIcon: ImageView
    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etRepeatPassword: EditText
    private lateinit var btnSave: Button
    private var cameraImageUri: Uri? = null
    private var selectedImageUri: Uri? = null

    private lateinit var userName : String
    private lateinit var userEmail : String

    private var pendingOperations = 0

    private val userRepository by lazy { UserRepository() }
    private val authRepository by lazy { AuthRepository() }

    private val viewModel: EditProfileViewModel by viewModels {
        EditProfileViewModelFactory(userRepository, authRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        preferenceManager = PreferenceManager(this)

        val _uid = preferenceManager.getString(AppUtils.LOGGED_IN_UID, "")

        btnBack = findViewById(R.id.btnBack)
        imgProfile = findViewById(R.id.imgProfile)
        imgEditIcon = findViewById(R.id.imgEditIcon)
        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etRepeatPassword = findViewById(R.id.etRePassword)
        btnSave = findViewById(R.id.btnSave)


        viewModel.userDetails.observe(this) { userDetails ->
            userDetails?.let { user ->

                userName = user.name
                userEmail = user.email

                etName.setText(userName)
                etEmail.setText(userEmail)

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

        viewModel.userImageUrl.observe(this) {
            pendingOperations--
            if (it != null) {
                Toast.makeText(this, "Image Uploaded Successfully", Toast.LENGTH_SHORT).show()
                finishActivity()
            } else {
                Toast.makeText(this, "Image couldn't be uploaded", Toast.LENGTH_SHORT).show()
                resetButtonState()
            }
        }

        viewModel.userName.observe(this) {
            pendingOperations--
            if (it != null) {
                Toast.makeText(this, "User name has been updated", Toast.LENGTH_SHORT).show()
                finishActivity()
            } else {
                Toast.makeText(this, "User name couldn't be updated", Toast.LENGTH_SHORT).show()
                resetButtonState()
            }
        }

        viewModel.userEmail.observe(this) {
            pendingOperations--
            if (it != null) {
                Toast.makeText(this, "User email has been updated", Toast.LENGTH_SHORT).show()
                finishActivity()
            } else {
                Toast.makeText(this, "User email couldn't be updated", Toast.LENGTH_SHORT).show()
                resetButtonState()
            }
        }

        viewModel.userPassword.observe(this) {
            pendingOperations--
            if (it != null) {
                Toast.makeText(this, "User password has been updated", Toast.LENGTH_SHORT).show()
                finishActivity()
            } else {
                Toast.makeText(this, "User password couldn't be updated", Toast.LENGTH_SHORT).show()
                resetButtonState()
            }
        }

        viewModel.getUserDetails(_uid.toString());

        btnBack.setOnClickListener {
            finish()
        }

        imgEditIcon.setOnClickListener {
            checkPermissionsAndShowPicker()
        }

        btnSave.setOnClickListener {
            saveProfile()
        }

        val uid = preferenceManager.getString(AppUtils.LOGGED_IN_UID)
        if (!uid.isNullOrEmpty()) {
            viewModel.getUserDetails(uid)
        }

    }

    private fun finishActivity(){
        if(pendingOperations == 0){
            finish()
        }
    }

    private fun resetButtonState() {
        btnSave.isEnabled = true
        btnSave.text = "Save Changes"
    }


    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedImageUri = uri
                loadImagePreview(uri)
            }
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            cameraImageUri?.let { uri ->
                selectedImageUri = uri
                loadImagePreview(uri)
            } ?: run {
                result.data?.extras?.get("data")?.let { bitmap ->
                    val uri = saveBitmapToFile(bitmap as Bitmap)
                    uri?.let {
                        selectedImageUri = it
                        loadImagePreview(it)
                    }
                }
            }
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            showImagePickerDialog()
        } else {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkPermissionsAndShowPicker() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions.add(Manifest.permission.CAMERA)
        }

        if (permissions.isEmpty()) {
            showImagePickerDialog()
        } else {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    private fun showImagePickerDialog() {
        val options = arrayOf("Camera", "Gallery")
        AlertDialog.Builder(this, R.style.Theme_Aesthetic_Dialog_Alert)
            .setTitle("Select Image")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openCamera()
                    1 -> openGallery()
                }
            }
            .create()
            .also { dialog ->
                dialog.show()
                // Set text colors to white for list items
                val listView = dialog.listView
                if (listView != null) {
                    for (i in 0 until listView.childCount) {
                        val child = listView.getChildAt(i)
                        if (child is TextView) {
                            child.setTextColor(getColor(android.R.color.white))
                            val font = ResourcesCompat.getFont(this, R.font.outfit_medium)
                            if (font != null) child.typeface = font
                        }
                    }
                }
            }
    }

    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        try {
            val photoFile = File(cacheDir, "profile_${System.currentTimeMillis()}.jpg")
            cameraImageUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )
            intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri)
            cameraLauncher.launch(intent)
        } catch (e: Exception) {
            cameraLauncher.launch(intent)
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        galleryLauncher.launch(intent)
    }

    private fun saveBitmapToFile(bitmap: Bitmap): Uri? {
        return try {
            val file = File(cacheDir, "profile_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            outputStream.flush()
            outputStream.close()
            FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun loadImagePreview(uri: Uri) {
        Glide.with(this)
            .load(uri)
            .circleCrop()
            .placeholder(R.drawable.ic_profile_placeholder)
            .into(imgProfile)
    }

    private fun saveProfile() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val repeatPassword = etRepeatPassword.text.toString().trim()


        if (name.isEmpty()) {
            etName.error = "Name cannot be empty"
            etName.requestFocus()
            return
        }

        if (email.isEmpty()) {
            etEmail.error = "Email cannot be empty"
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Please enter a valid email"
            etEmail.requestFocus()
            return
        }

        if(!repeatPassword.isEmpty()){
            if(password.isEmpty()){
                etPassword.error = "Password cannot be empty"
                etPassword.requestFocus()
                return
            }else if(password != repeatPassword){
                etRepeatPassword.error = "Passwords do not match"
                etRepeatPassword.requestFocus()
                return
            }
        }

        if(!password.isEmpty()){
            if(repeatPassword.isEmpty()){
                etRepeatPassword.error = "Repeat password cannot be empty"
                etRepeatPassword.requestFocus()
                return
            }
        }

        val uid = preferenceManager.getString(AppUtils.LOGGED_IN_UID)
        if (uid.isNullOrEmpty()) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show()
            return
        }

        btnSave.isEnabled = false
        btnSave.text = "Saving..."

        if (userName != etName.text.toString()){
            pendingOperations++
            viewModel.updateUserName(uid, name)
        }

        if (userEmail != etEmail.text.toString()){
            pendingOperations++
            viewModel.updateUserEmail(uid, email)
        }

        if(!password.isEmpty() && password == repeatPassword){
            pendingOperations++
            viewModel.updateUserPassword(uid, password)
        }

        lifecycleScope.launch {
            try {
                selectedImageUri?.let { uri ->
                    Toast.makeText(this@EditProfileActivity, "Uploading image...", Toast.LENGTH_SHORT).show()
                    pendingOperations++
                    viewModel.uploadProfileImage(uid, uri)
                    delay(500)
                }

            } catch (e: Exception) {
                Toast.makeText(this@EditProfileActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                resetButtonState()
            }
        }


    }
}