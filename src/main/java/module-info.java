module org.example.processlab {
    requires javafx.controls;
    requires javafx.fxml;

    opens org.example.processlab.control to javafx.fxml;

    exports org.example.processlab;
}