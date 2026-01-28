import java.time.LocalDateTime;
import java.util.Objects;

    public class StockMovement {
        private Integer id;
        private Integer ingredientId;
        private Double quantity;
        private String unit;
        private LocalDateTime movementDate;


        public StockMovement() {}

        public StockMovement(Integer id, Integer ingredientId, Double quantity, String unit, LocalDateTime movementDate) {
            this.id = id;
            this.ingredientId = ingredientId;
            this.quantity = quantity;
            this.unit = unit;
            this.movementDate = movementDate;
        }


        public Integer getId() { return id; }
        public void setId(Integer id) { this.id = id; }

        public Integer getIngredientId() { return ingredientId; }
        public void setIngredientId(Integer ingredientId) { this.ingredientId = ingredientId; }

        public Double getQuantity() { return quantity; }
        public void setQuantity(Double quantity) { this.quantity = quantity; }

        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }

        public LocalDateTime getMovementDate() { return movementDate; }
        public void setMovementDate(LocalDateTime movementDate) { this.movementDate = movementDate; }

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;
            StockMovement that = (StockMovement) o;
            return Objects.equals(id, that.id) &&
                   Objects.equals(ingredientId, that.ingredientId) &&
                   Objects.equals(quantity, that.quantity) &&
                   Objects.equals(unit, that.unit) &&
                   Objects.equals(movementDate, that.movementDate);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, ingredientId, quantity, unit, movementDate);
        }

        @Override
        public String toString() {
            return "StockMovement{" +
                   "id=" + id +
                   ", ingredientId=" + ingredientId +
                   ", quantity=" + quantity +
                   ", unit='" + unit + '\'' +
                   ", movementDate=" + movementDate +
                   '}';
        }
}
