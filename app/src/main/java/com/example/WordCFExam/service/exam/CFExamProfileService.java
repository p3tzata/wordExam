package com.example.WordCFExam.service.exam;

import android.app.Application;

import com.example.WordCFExam.entity.exam.CFExamProfile;
import com.example.WordCFExam.repository.exam.CFExamProfileRepository;
import com.example.WordCFExam.service.base.BaseNameCrudService;
import com.example.WordCFExam.service.base.NameableCrudService;


public class CFExamProfileService extends BaseNameCrudService<CFExamProfileRepository, CFExamProfile>
implements NameableCrudService<CFExamProfile> {

    public CFExamProfileService(Application application) {
        super(application,new CFExamProfileRepository(application));
    }

    public CFExamProfile findDefault(Long profileID) {
        return getRepository().findDefault(profileID);
    }

    public void setDefault(CFExamProfile cfExamProfile) {
        getRepository().setDefault(cfExamProfile.getProfileID(), cfExamProfile.getCFExamProfileID());
    }

    public void unsetDefault(CFExamProfile cfExamProfile) {
        getRepository().clearDefault(cfExamProfile.getProfileID());
    }


}
