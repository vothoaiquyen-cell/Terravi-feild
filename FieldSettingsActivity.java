package com.terravii.hy820scanner;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình quản lý danh sách trường nhập liệu động (thêm/xóa).
 * Ví dụ: "Tên hàng", "Số lượng", "Vị trí kệ hàng"...
 * Các trường này sẽ hiện ra trong TagDetailActivity cho mỗi mã quét.
 */
public class FieldSettingsActivity extends AppCompatActivity {

    private List<String> fieldNames;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_field_settings);

        fieldNames = new ArrayList<>(FieldsConfig.getFieldNames(this));

        ListView listView = findViewById(R.id.fieldListView);
        EditText newFieldInput = findViewById(R.id.newFieldInput);
        Button addButton = findViewById(R.id.addFieldButton);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, fieldNames);
        listView.setAdapter(adapter);

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            fieldNames.remove(position);
            adapter.notifyDataSetChanged();
            FieldsConfig.saveFieldNames(this, fieldNames);
            Toast.makeText(this, "Đã xóa (giữ để xóa trường)", Toast.LENGTH_SHORT).show();
            return true;
        });

        addButton.setOnClickListener((View v) -> {
            String name = newFieldInput.getText().toString().trim();
            if (name.isEmpty()) return;
            if (fieldNames.contains(name)) {
                Toast.makeText(this, "Trường đã tồn tại", Toast.LENGTH_SHORT).show();
                return;
            }
            fieldNames.add(name);
            adapter.notifyDataSetChanged();
            FieldsConfig.saveFieldNames(this, fieldNames);
            newFieldInput.setText("");
        });
    }
}
