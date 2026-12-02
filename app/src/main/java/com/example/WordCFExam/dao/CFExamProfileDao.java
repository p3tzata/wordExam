package com.example.WordCFExam.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.example.WordCFExam.dao.base.NameableCrudDao;
import com.example.WordCFExam.entity.exam.CFExamProfile;

import java.util.List;
@Dao
public abstract class CFExamProfileDao implements NameableCrudDao<CFExamProfile> {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public abstract Long insert(CFExamProfile entity);

    @Update
    public abstract Integer update(CFExamProfile entity);

    @Delete
    public abstract Integer delete(CFExamProfile entity);

    @Query("SELECT * FROM CFExamProfile p where p.CFExamProfileID=:ID")
    abstract public CFExamProfile findByID(Long ID);


    @Query("SELECT * FROM CFExamProfile p where p.profileID=:profileID and p.isDefault=1 limit 1")
    abstract public CFExamProfile findDefault(Long profileID);

    @Query("UPDATE CFExamProfile SET isDefault=0 where profileID=:profileID")
    abstract public void clearDefault(Long profileID);

    @Query("UPDATE CFExamProfile SET isDefault=1 where CFExamProfileID=:cfExamProfileID")
    abstract void markDefault(Long cfExamProfileID);

    @Transaction
    public void setDefault(Long profileID, Long cfExamProfileID) {
        clearDefault(profileID);
        markDefault(cfExamProfileID);
    }

    @Override
    @Query("SELECT * FROM CFExamProfile l where l.ProfileID=:parentID and l.name like '%'||:contains||'%' order by l.name")
    abstract public List<CFExamProfile> findAllOrderAlphabetic(Long parentID, String contains);
}
