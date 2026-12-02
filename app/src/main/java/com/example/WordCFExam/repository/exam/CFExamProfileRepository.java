package com.example.WordCFExam.repository.exam;

import android.app.Application;

import com.example.WordCFExam.dao.CFExamProfileDao;
import com.example.WordCFExam.entity.exam.CFExamProfile;
import com.example.WordCFExam.repository.BaseNameCrudRepository;

public class CFExamProfileRepository extends BaseNameCrudRepository<CFExamProfileDao, CFExamProfile> {

    public CFExamProfileRepository(Application application) {
        super(application);
        super.setDao(super.getAppDatabase().cfExamProfileDao());
    }

    public CFExamProfile findDefault(Long profileID) {
        return getDao().findDefault(profileID);
    }

    public void setDefault(Long profileID, Long cfExamProfileID) {
        getDao().setDefault(profileID, cfExamProfileID);
    }

    public void clearDefault(Long profileID) {
        getDao().clearDefault(profileID);
    }
}
