package com.bookmyshow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class screenCreateRequestDto {
    @NotNull private Long theatreId;
    @NotBlank @Size(max = 80) private String name;
    /** Rows are named A to Z. */
    @NotNull @Min(1) @Max(26) private Integer totalRows;
    @NotNull @Min(1) @Max(40) private Integer totalSeatsPerRow;
    public Long getTheatreId() { return theatreId; }
    public void setTheatreId(Long theatreId) { this.theatreId = theatreId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getTotalRows() { return totalRows; }
    public void setTotalRows(Integer totalRows) { this.totalRows = totalRows; }
    public Integer getTotalSeatsPerRow() { return totalSeatsPerRow; }
    public void setTotalSeatsPerRow(Integer totalSeatsPerRow) { this.totalSeatsPerRow = totalSeatsPerRow; }
}
