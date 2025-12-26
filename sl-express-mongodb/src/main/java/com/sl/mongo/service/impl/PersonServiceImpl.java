package com.sl.mongo.service.impl;


import com.mongodb.client.result.UpdateResult;
import com.sl.mongo.entity.Person;
import com.sl.mongo.service.PersonService;
import org.bson.types.ObjectId;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class PersonServiceImpl implements PersonService {

    @Resource
    private MongoTemplate mongoTemplate;

    @Override
    public void savePerson(Person person) {
        mongoTemplate.save(person);
    }

    @Override
    public void update(Person person) {
        //更新的条件
        Query query = Query.query(Criteria.where("id").is(person.getId()));
        //更新的数据
        Update update = Update.update("name", person.getName())
                .set("age", person.getAge())
                .set("location", person.getLocation())
                .set("address", person.getAddress());
        //更新的类

        UpdateResult updateResult = mongoTemplate.updateMulti(query, update, Person.class);
        System.out.println(updateResult);
        System.out.println(updateResult.getModifiedCount());
    }

    @Override
    public List<Person> queryPersonListByName(String name) {

        Query query = Query.query(Criteria.where("name").is(name));
        return mongoTemplate.find(query, Person.class);
    }

    @Override
    public List<Person> queryPersonPageList(int page, int pageSize) {
        //设置分页参数
        PageRequest pageRequest = PageRequest.of(page-1,pageSize, Sort.by(Sort.Order.desc("age")));
        //查询分页数据
        Query query = new Query().with(pageRequest);
        return mongoTemplate.find(query, Person.class);
    }

    @Override
    public void deleteById(String id) {
        //删除的条件
        Query query = Query.query(Criteria.where("id").is(new ObjectId(id)));
        mongoTemplate.remove(query, Person.class);
    }
}
