package com.bookmyshow.dto;

public class screenResponseDto {
    private Long id;
    private Long theatreId;
    private String theatreName;
    private String name;
    private Integer totalRows;
    private Integer totalSeatsPerRow;
    private Boolean active;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTheatreId() { return theatreId; }
    public void setTheatreId(Long theatreId) { this.theatreId = theatreId; }
    public String getTheatreName() { return theatreName; }
    public void setTheatreName(String theatreName) { this.theatreName = theatreName; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getTotalRows() { return totalRows; }
    public void setTotalRows(Integer totalRows) { this.totalRows = totalRows; }
    public Integer getTotalSeatsPerRow() { return totalSeatsPerRow; }
    public void setTotalSeatsPerRow(Integer totalSeatsPerRow) { this.totalSeatsPerRow = totalSeatsPerRow; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
