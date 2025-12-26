package com.sl.sdn.repository.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.stream.StreamUtil;
import cn.hutool.core.util.StrUtil;
import com.sl.sdn.dto.OrganDTO;
import com.sl.sdn.dto.TransportLineNodeDTO;
import com.sl.sdn.entity.node.AgencyEntity;
import com.sl.sdn.enums.OrganTypeEnum;
import com.sl.sdn.repository.TransportLineRepository;
import com.sl.transport.common.util.BeanUtil;
import org.neo4j.driver.internal.value.PointValue;
import org.neo4j.driver.types.Path;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Component
public class TransportLineRepositoryImpl implements TransportLineRepository {

    @Resource
    private Neo4jClient neo4jClient;

    @Override
    public TransportLineNodeDTO findShortestPath(AgencyEntity start, AgencyEntity end) {

        //1，编写cypher语句

        String label = AgencyEntity.class.getAnnotation(Node.class).value()[0];
        String cypherQuery = StrUtil.format("MATCH path = shortestPath((n:{}) -[*..10]->(m:{}))\n" +
                "WHERE n.bid = $start AND m.bid = $end\n" +
                "RETURN path", label, label) ;

        //2.执行查询，封装dto
        return neo4jClient.query(cypherQuery)//指定执行语句
                .bind(start.getBid()).to("start")//绑定参数
                .bind(end.getBid()).to("end")
                .fetchAs(TransportLineNodeDTO.class)
                .mappedBy((typeSystem, record) -> {//解析查询到数据，将数据转化为dto对象
                    Path path = record.get(0).asPath();
                    //解析路径为dto对象
                    return parsePathToDTO(path);
                })
                .one().orElse(null);

    }

    @Override
    public TransportLineNodeDTO findCheapestPath(AgencyEntity start, AgencyEntity end) {
        //1，编写cypher语句

        String label = AgencyEntity.class.getAnnotation(Node.class).value()[0];
        String cypherQuery = StrUtil.format("MATCH path = (n:{}) -[*..10]->(m:{})\n" +
                "WHERE n.name = $start AND m.name = $end\n" +
                "UNWIND relationships(path) AS r\n" +
                "WITH sum(r.cost) AS cost, path\n" +
                "RETURN path ORDER BY cost ASC, LENGTH(path) ASC LIMIT 1", label, label) ;

        //2.执行查询，封装dto
        return neo4jClient.query(cypherQuery)//指定执行语句
                .bind(start.getBid()).to("start")//绑定参数
                .bind(end.getBid()).to("end")
                .fetchAs(TransportLineNodeDTO.class)
                .mappedBy((typeSystem, record) -> {//解析查询到数据，将数据转化为dto对象
                    Path path = record.get(0).asPath();
                    //解析路径为dto对象
                    return parsePathToDTO(path);
                })
                .one().orElse(null);
    }

    private TransportLineNodeDTO parsePathToDTO(Path path) {
        TransportLineNodeDTO transportLineNodeDTO = new TransportLineNodeDTO();
        //获取路线中节点
        List<OrganDTO> organDTOList = StreamUtil.of(path.nodes())
                .map(node -> {
                    Map<String, Object> map = node.asMap();
                    OrganDTO organDTO = BeanUtil.toBeanIgnoreError(map, OrganDTO.class);
                    //获取类型
                    OrganTypeEnum organTypeEnum = OrganTypeEnum.valueOf(CollUtil.getFirst(node.labels()));
                    organDTO.setType(organTypeEnum.getCode());
                    //设置经纬度数据
                    organDTO.setLatitude(BeanUtil.getProperty(map.get("location"),"x"));
                    organDTO.setLongitude(BeanUtil.getProperty(map.get("location"),"y"));
                    return organDTO;
                })
                .collect(Collectors.toList());
        transportLineNodeDTO.setNodeList(organDTOList);
        //获取路线中总成本
        double cost = StreamUtil.of(path.relationships())
                .mapToDouble(value -> Convert.toDouble(value.asMap().get("cost"),0d))
                .sum();
        transportLineNodeDTO.setCost(cost);
        return transportLineNodeDTO;
    }
}
