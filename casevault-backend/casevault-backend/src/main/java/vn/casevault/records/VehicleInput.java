package vn.casevault.records;

/** Form Phuong tien (script.js: CFG.veh). */
public record VehicleInput(String vtype, String plate, String brand, String color, String chassis, String engine,
                           String note, boolean confirmDuplicate) {
}
