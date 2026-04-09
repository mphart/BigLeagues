package com.bigleagues.stream.api;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

public class Permissions {

    public interface Callback<T>{
        void onGranted(T data);
        void onDenied();
    }

    public Permissions(){

    }


}
