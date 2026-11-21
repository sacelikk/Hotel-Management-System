package org.apache.maven.archetypes.hotelflow.dao;

import org.apache.maven.archetypes.hotelflow.Model.RoomCategory;

public class RoomCategoryDao extends GenericDao<RoomCategory, Integer> {

    public RoomCategoryDao() {
        super(RoomCategory.class);
    }
}
